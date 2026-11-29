package com.example.farm.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.PageResult;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.OrderCreateDTO;
import com.example.farm.dto.OrderSendDTO;
import com.example.farm.entity.Address;
import com.example.farm.entity.Cart;
import com.example.farm.entity.Goods;
import com.example.farm.entity.Order;
import com.example.farm.entity.OrderItem;
import com.example.farm.entity.OrderLog;
import com.example.farm.entity.User;
import com.example.farm.mapper.AddressMapper;
import com.example.farm.mapper.CartMapper;
import com.example.farm.mapper.OrderItemMapper;
import com.example.farm.mapper.OrderLogMapper;
import com.example.farm.mapper.OrderMapper;
import com.example.farm.mapper.UserMapper;
import com.example.farm.service.GoodsService;
import com.example.farm.service.OrderService;
import com.example.farm.vo.CartVO;
import com.example.farm.vo.OrderExportVO;
import com.example.farm.vo.OrderItemVO;
import com.example.farm.vo.OrderVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_CART_SIZE = 200;
    private static final String DEFAULT_UNIT = "份";

    /**
     * 导出上限：防止一次把全库订单读进内存，超出时提示按条件筛选。
     */
    private static final int MAX_EXPORT_ROWS = 5000;
    private static final int MAX_SUMMARY_LENGTH = 1000;
    private static final DateTimeFormatter EXPORT_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final int STATUS_PENDING_PAY = 0;
    private static final int STATUS_PENDING_SEND = 1;
    private static final int STATUS_SENT = 2;
    private static final int STATUS_FINISHED = 3;
    private static final int STATUS_CANCELLED = 4;

    private static final String ROLE_BUYER = "buyer";
    private static final String ROLE_FARMER = "farmer";
    private static final String ROLE_ADMIN = "admin";

    @Resource
    private CartMapper cartMapper;

    @Resource
    private AddressMapper addressMapper;

    @Resource
    private OrderItemMapper orderItemMapper;

    @Resource
    private OrderLogMapper orderLogMapper;

    @Resource
    private GoodsService goodsService;

    @Resource
    private UserMapper userMapper;

    // ==================== 下单 ====================
    /** 创建订单：锁购物车、校验商品、按农户拆单、扣库存并写流转日志。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<OrderVO> createOrder(Integer buyerId, OrderCreateDTO dto) {
        List<Integer> cartIds = normalizeCartIds(dto);
        Address address = getBuyerAddress(buyerId, dto.getAddressId());
        String receiverName = StrUtil.trim(address.getReceiverName());
        String receiverPhone = StrUtil.trim(address.getReceiverPhone());
        String addressText = buildAddress(address);
        if (StrUtil.isBlank(addressText)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "收货地址不能为空");
        }
        if (addressText.length() > 200) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "收货地址过长，请精简后重试");
        }

        // 1. 锁定本次结算的购物车行：同一批 cartId 并发提交时，只有一个事务能通过。
        //    先锁再查，避免「两个请求都读到购物车、都生成订单」。
        List<Cart> lockedCarts = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getBuyerId, buyerId)
                .in(Cart::getId, cartIds)
                .orderByAsc(Cart::getId)
                .last("FOR UPDATE"));
        if (lockedCarts.size() != cartIds.size()) {
            // 锁定失败时再区分「记录不存在」和「属于其他买家」，便于前端处理
            List<Cart> existCarts = cartMapper.selectBatchIds(cartIds);
            if (existCarts.size() != cartIds.size()) {
                throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "购物车记录不存在");
            }
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        // 2. 查询购物车商品的实时信息（价格、库存、上下架状态、产地快照等）
        List<CartVO> cartItems = cartMapper.selectCartListByIds(buyerId, cartIds);
        if (cartItems.size() != cartIds.size()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车数据已变化，请刷新后重试");
        }

        // 3. 逐项校验商品状态、库存和归属
        for (CartVO item : cartItems) {
            checkCartItem(item, buyerId);
        }

        // 4. 删除已结算购物车行；事务失败会回滚，购物车不会丢
        int deleted = cartMapper.delete(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getBuyerId, buyerId)
                .in(Cart::getId, cartIds));
        if (deleted != cartIds.size()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车数据已变化，请刷新后重试");
        }

        // 5. 按 farmerId 拆单；TreeMap 保证拆单顺序稳定
        Map<Integer, List<CartVO>> groups = cartItems.stream()
                .collect(Collectors.groupingBy(CartVO::getFarmerId, TreeMap::new, Collectors.toList()));

        // 6. 所有商品按 goodsId 升序扣库存，降低多商品并发结算的死锁概率。
        //    扣减失败会抛异常，整个事务（含已删购物车、已写订单）一起回滚。
        List<CartVO> allItems = new ArrayList<>(cartItems);
        allItems.sort(Comparator.comparing(CartVO::getGoodsId));
        for (CartVO item : allItems) {
            deductStock(item);
        }

        // 7. 一个农户生成一张订单，并写入明细快照和创建日志
        List<OrderVO> createdOrders = new ArrayList<>();
        LocalDateTime createTime = LocalDateTime.now();
        for (Map.Entry<Integer, List<CartVO>> entry : groups.entrySet()) {
            Integer farmerId = entry.getKey();
            List<CartVO> farmerItems = entry.getValue();
            farmerItems.sort(Comparator.comparing(CartVO::getGoodsId));

            BigDecimal totalPrice = BigDecimal.ZERO;
            for (CartVO item : farmerItems) {
                totalPrice = totalPrice.add(item.getPrice().multiply(BigDecimal.valueOf(item.getNum())));
            }
            totalPrice = totalPrice.setScale(2, RoundingMode.HALF_UP);

            Order order = new Order();
            order.setOrderNo(generateOrderNo());
            order.setBuyerId(buyerId);
            order.setFarmerId(farmerId);
            order.setTotalPrice(totalPrice);
            order.setOrderStatus(STATUS_PENDING_PAY);
            order.setReceiverName(receiverName);
            order.setReceiverPhone(receiverPhone);
            order.setAddress(addressText);
            order.setRemark(StrUtil.trimToNull(dto.getRemark()));
            order.setCreateTime(createTime);
            if (!this.save(order)) {
                throw new BusinessException(ResultCode.ERROR.getCode(), "订单创建失败，请重试");
            }

            List<OrderItem> savedItems = new ArrayList<>();
            for (CartVO item : farmerItems) {
                OrderItem orderItem = new OrderItem();
                orderItem.setOrderId(order.getId());
                orderItem.setGoodsId(item.getGoodsId());
                orderItem.setFarmerId(farmerId);
                orderItem.setGoodsName(item.getGoodsName());
                orderItem.setGoodsImage(item.getImageUrl());
                orderItem.setOrigin(item.getOrigin());
                orderItem.setNum(item.getNum());
                orderItem.setSinglePrice(item.getPrice());
                orderItem.setUnit(StrUtil.isBlank(item.getUnit()) ? DEFAULT_UNIT : item.getUnit());
                orderItemMapper.insert(orderItem);
                savedItems.add(orderItem);
            }

            saveLog(order.getId(), order.getOrderNo(), null, STATUS_PENDING_PAY,
                    buyerId, ROLE_BUYER, "创建订单");

            String farmerName = farmerItems.get(0).getFarmerName();
            if (StrUtil.isBlank(farmerName)) {
                farmerName = getFarmerName(farmerId);
            }
            createdOrders.add(toVO(order, farmerName, toItemVOList(savedItems)));
        }
        return createdOrders;
    }

    // ==================== 买家订单列表 ====================
    @Override
    public PageResult<OrderVO> buyerList(Integer buyerId, Integer pageNum, Integer pageSize,
                                         Integer orderStatus) {
        checkOrderStatusFilter(orderStatus);
        Page<Order> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getBuyerId, buyerId)
                .eq(orderStatus != null, Order::getOrderStatus, orderStatus)
                .orderByDesc(Order::getCreateTime)
                .orderByDesc(Order::getId);
        this.page(page, wrapper);
        return toPageResult(page);
    }

    // ==================== 农户订单列表 ====================
    @Override
    public PageResult<OrderVO> farmerList(Integer farmerId, Integer pageNum, Integer pageSize,
                                          Integer orderStatus) {
        checkOrderStatusFilter(orderStatus);
        Page<Order> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getFarmerId, farmerId)
                .eq(orderStatus != null, Order::getOrderStatus, orderStatus)
                .orderByDesc(Order::getCreateTime)
                .orderByDesc(Order::getId);
        this.page(page, wrapper);
        return toPageResult(page);
    }

    // ==================== 管理员订单列表 ====================
    @Override
    public PageResult<OrderVO> adminList(Integer pageNum, Integer pageSize,
                                         Integer orderStatus, String orderNo) {
        checkOrderStatusFilter(orderStatus);
        String keyword = escapeLike(orderNo);
        Page<Order> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(orderStatus != null, Order::getOrderStatus, orderStatus)
                .apply(keyword != null, "order_no LIKE CONCAT('%', {0}, '%') ESCAPE '!'", keyword)
                .orderByDesc(Order::getCreateTime)
                .orderByDesc(Order::getId);
        this.page(page, wrapper);
        return toPageResult(page);
    }

    // ==================== 订单详情 ====================
    /** 订单详情：按角色校验归属后组装明细。 */
    @Override
    public OrderVO getDetail(Integer orderId, Integer userId, String role) {
        Order order = getOrder(orderId);
        if (ROLE_BUYER.equals(role)) {
            if (!Objects.equals(order.getBuyerId(), userId)) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        } else if (ROLE_FARMER.equals(role)) {
            if (!Objects.equals(order.getFarmerId(), userId)) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        } else if (!ROLE_ADMIN.equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getId));
        return toVO(order, getFarmerName(order.getFarmerId()), toItemVOList(items));
    }

    // ==================== 管理员订单导出 ====================
    /** 管理员导出数据：先校验总条数上限再批量组装。 */
    @Override
    public List<OrderExportVO> adminExportList(Integer orderStatus, String orderNo) {
        checkOrderStatusFilter(orderStatus);
        String keyword = escapeLike(orderNo);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(orderStatus != null, Order::getOrderStatus, orderStatus)
                .apply(keyword != null, "order_no LIKE CONCAT('%', {0}, '%') ESCAPE '!'", keyword);
        return toExportList(wrapper);
    }

    // ==================== 农户订单导出 ====================
    /** 农户导出数据：只查当前农户自己的订单。 */
    @Override
    public List<OrderExportVO> farmerExportList(Integer farmerId) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getFarmerId, farmerId);
        return toExportList(wrapper);
    }

    // ==================== 买家付款 ====================
    /** 买家付款：条件更新待付款为待发货，并写流转日志。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void payOrder(Integer orderId, Integer buyerId) {
        Order order = getOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(STATUS_PENDING_PAY).equals(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "订单状态不正确，只有待付款订单才能付款");
        }

        LocalDateTime now = LocalDateTime.now();
        int rows = baseMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getBuyerId, buyerId)
                .eq(Order::getOrderStatus, STATUS_PENDING_PAY)
                .set(Order::getOrderStatus, STATUS_PENDING_SEND)
                .set(Order::getPayTime, now));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变化，请刷新后重试");
        }

        saveLog(orderId, order.getOrderNo(), STATUS_PENDING_PAY, STATUS_PENDING_SEND,
                buyerId, ROLE_BUYER, "买家付款");
    }

    // ==================== 农户发货 ====================
    /** 农户发货：校验归属与状态后写入物流单号。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendOrder(OrderSendDTO dto, Integer farmerId) {
        if (dto == null || dto.getOrderId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单id不能为空");
        }
        Order order = getOrder(dto.getOrderId());
        if (!Objects.equals(order.getFarmerId(), farmerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(STATUS_PENDING_SEND).equals(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "订单状态不正确，只有待发货订单才能发货");
        }
        String logisticsNo = StrUtil.trim(dto.getLogisticsNo());
        if (StrUtil.isBlank(logisticsNo)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "物流单号不能为空");
        }

        LocalDateTime now = LocalDateTime.now();
        int rows = baseMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getFarmerId, farmerId)
                .eq(Order::getOrderStatus, STATUS_PENDING_SEND)
                .set(Order::getOrderStatus, STATUS_SENT)
                .set(Order::getLogisticsNo, logisticsNo)
                .set(Order::getSendTime, now));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变化，请刷新后重试");
        }

        saveLog(order.getId(), order.getOrderNo(), STATUS_PENDING_SEND, STATUS_SENT,
                farmerId, ROLE_FARMER, "农户发货");
    }

    // ==================== 买家确认收货 ====================
    /** 买家确认收货：已发货转为已完成。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receiveOrder(Integer orderId, Integer buyerId) {
        Order order = getOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(STATUS_SENT).equals(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "订单状态不正确，只有已发货订单才能确认收货");
        }

        LocalDateTime now = LocalDateTime.now();
        int rows = baseMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getBuyerId, buyerId)
                .eq(Order::getOrderStatus, STATUS_SENT)
                .set(Order::getOrderStatus, STATUS_FINISHED)
                .set(Order::getFinishTime, now));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变化，请刷新后重试");
        }

        saveLog(orderId, order.getOrderNo(), STATUS_SENT, STATUS_FINISHED,
                buyerId, ROLE_BUYER, "买家确认收货");
    }

    // ==================== 买家取消订单 ====================
    /** 买家取消待付款订单，回补库存与销量并写日志。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Integer orderId, Integer buyerId) {
        Order order = getOrder(orderId);
        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(STATUS_PENDING_PAY).equals(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "订单状态不正确，只有待付款订单可以取消");
        }

        LocalDateTime now = LocalDateTime.now();
        int rows = baseMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getBuyerId, buyerId)
                .eq(Order::getOrderStatus, STATUS_PENDING_PAY)
                .set(Order::getOrderStatus, STATUS_CANCELLED)
                .set(Order::getCancelTime, now));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态已变化，请刷新后重试");
        }

        // 回补库存、回滚下单时增加的销量
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getGoodsId));
        for (OrderItem item : items) {
            LambdaUpdateWrapper<Goods> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(Goods::getId, item.getGoodsId())
                    .setSql("stock = stock + " + item.getNum())
                    .setSql("sales = sales - " + item.getNum());
            if (!goodsService.update(wrapper)) {
                // 商品可能已被逻辑删除；订单仍允许取消，但库存/销量无法回补，记录告警便于排查
                log.warn("取消订单回补商品失败：orderId={}, goodsId={}, num={}",
                        orderId, item.getGoodsId(), item.getNum());
            }
        }

        saveLog(orderId, order.getOrderNo(), STATUS_PENDING_PAY, STATUS_CANCELLED,
                buyerId, ROLE_BUYER, "买家取消订单");
    }

    // ==================== 工具 ====================
    /** 查询收货地址并校验买家归属。 */
    private Address getBuyerAddress(Integer buyerId, Integer addressId) {
        if (addressId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请选择收货地址");
        }
        Address address = addressMapper.selectById(addressId);
        if (address == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "收货地址不存在");
        }
        if (!Objects.equals(address.getUserId(), buyerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return address;
    }

    /**
     * 把省、市、区、详细地址拼成 orders.address 快照；空字段跳过。
     */
    private String buildAddress(Address address) {
        StringBuilder sb = new StringBuilder();
        appendAddressPart(sb, address.getProvince());
        appendAddressPart(sb, address.getCity());
        appendAddressPart(sb, address.getDistrict());
        appendAddressPart(sb, address.getDetail());
        return sb.toString().trim();
    }

    /** 向地址快照追加非空片段。 */
    private void appendAddressPart(StringBuilder sb, String part) {
        if (StrUtil.isNotBlank(part)) {
            sb.append(part.trim());
        }
    }

    /** 按 id 查询订单，不存在时抛 404。 */
    private Order getOrder(Integer orderId) {
        Order order = getById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        return order;
    }

    /** 校验并规范化 cartIds：去空、去重并限制数量上限。 */
    private List<Integer> normalizeCartIds(OrderCreateDTO dto) {
        if (dto == null || dto.getCartIds() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请选择要结算的商品");
        }
        List<Integer> cartIds = dto.getCartIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (cartIds.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请选择要结算的商品");
        }
        if (cartIds.size() > MAX_CART_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "一次最多结算 " + MAX_CART_SIZE + " 件商品");
        }
        return cartIds;
    }

    /**
     * 下单前的单项校验：商品必须存在、未删除、审核通过、上架中，库存足够且不能自购。
     */
    private void checkCartItem(CartVO item, Integer buyerId) {
        String name = goodsName(item);
        if (item.getGoodsId() == null || item.getFarmerId() == null
                || !Integer.valueOf(0).equals(item.getIsDelete())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "不存在或已删除");
        }
        if (!Integer.valueOf(1).equals(item.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "未通过审核");
        }
        if (!Integer.valueOf(1).equals(item.getIsSale())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "已下架");
        }
        if (item.getNum() == null || item.getNum() <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "购买数量不正确");
        }
        if (item.getStock() == null || item.getNum() > item.getStock()) {
            // 按阶段7验收口径：下单时库存不足返回 500 + 明确提示，便于 4.2 并发测试断言
            throw new BusinessException(name + "库存不足，下单失败");
        }
        if (item.getPrice() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "价格异常");
        }
        if (Objects.equals(buyerId, item.getFarmerId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "不能购买自己的商品");
        }
    }

    /**
     * 防超卖核心：条件更新 stock >= num，同时累加销量；
     * 影响行数为 0 说明商品已失效或库存被其他事务扣走，抛异常让整个结算回滚。
     */
    private void deductStock(CartVO item) {
        LambdaUpdateWrapper<Goods> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Goods::getId, item.getGoodsId())
                .eq(Goods::getIsDelete, 0)
                .eq(Goods::getAuditStatus, 1)
                .eq(Goods::getIsSale, 1)
                .ge(Goods::getStock, item.getNum())
                .setSql("stock = stock - " + item.getNum())
                .setSql("sales = sales + " + item.getNum());
        if (!goodsService.update(wrapper)) {
            // 条件更新影响行数为 0：再查一次商品，区分已删除/未审核/下架/库存被并发扣走
            throwDeductFailure(item);
        }
    }

    /** 扣库存失败后复查商品状态，给出可读的失败原因。 */
    private void throwDeductFailure(CartVO item) {
        Goods latest = goodsService.getById(item.getGoodsId());
        String name = goodsName(item);
        if (latest == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "不存在或已删除");
        }
        if (!Integer.valueOf(1).equals(latest.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "未通过审核");
        }
        if (!Integer.valueOf(1).equals(latest.getIsSale())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "已下架");
        }
        throw new BusinessException(name + "库存不足，下单失败");
    }

    private void saveLog(Integer orderId, String orderNo, Integer fromStatus, Integer toStatus,
                         Integer operatorId, String operatorRole, String remark) {
        OrderLog log = new OrderLog();
        log.setOrderId(orderId);
        log.setOrderNo(orderNo);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setOperatorId(operatorId);
        log.setOperatorRole(operatorRole);
        log.setRemark(remark);
        orderLogMapper.insert(log);
    }

    /** 生成订单号：ORD 前缀 + 雪花 id，避免并发重复。 */
    private String generateOrderNo() {
        return "ORD" + IdUtil.getSnowflakeNextIdStr();
    }

    /** 分页订单转 VO：批量查明细和农户昵称，避免 N+1 查询。 */
    private PageResult<OrderVO> toPageResult(Page<Order> page) {
        List<Order> orders = page.getRecords();
        if (orders == null || orders.isEmpty()) {
            return new PageResult<>(page.getTotal(), Collections.<OrderVO>emptyList());
        }

        List<Integer> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        List<OrderItem> allItems = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds)
                .orderByAsc(OrderItem::getId));
        Map<Integer, List<OrderItemVO>> itemsByOrder = allItems.stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId,
                        Collectors.mapping(this::toItemVO, Collectors.toList())));

        Set<Integer> farmerIds = orders.stream()
                .map(Order::getFarmerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, String> farmerNames = new HashMap<>();
        if (!farmerIds.isEmpty()) {
            List<User> farmers = userMapper.selectBatchIds(farmerIds);
            for (User farmer : farmers) {
                farmerNames.put(farmer.getId(), displayName(farmer));
            }
        }

        List<OrderVO> records = orders.stream()
                .map(order -> toVO(order, farmerNames.get(order.getFarmerId()),
                        itemsByOrder.getOrDefault(order.getId(), Collections.<OrderItemVO>emptyList())))
                .collect(Collectors.toList());
        return new PageResult<>(page.getTotal(), records);
    }

    /** 订单实体转 VO。 */
    private OrderVO toVO(Order order, String farmerName, List<OrderItemVO> items) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setBuyerId(order.getBuyerId());
        vo.setFarmerId(order.getFarmerId());
        vo.setFarmerName(farmerName);
        vo.setTotalPrice(order.getTotalPrice());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setAddress(order.getAddress());
        vo.setRemark(order.getRemark());
        vo.setLogisticsNo(order.getLogisticsNo());
        vo.setCreateTime(order.getCreateTime());
        vo.setPayTime(order.getPayTime());
        vo.setSendTime(order.getSendTime());
        vo.setFinishTime(order.getFinishTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setItems(items);
        return vo;
    }

    /** 订单明细列表转 VO 列表。 */
    private List<OrderItemVO> toItemVOList(List<OrderItem> items) {
        return items.stream().map(this::toItemVO).collect(Collectors.toList());
    }

    /** 订单明细实体转 VO。 */
    private OrderItemVO toItemVO(OrderItem item) {
        OrderItemVO vo = new OrderItemVO();
        vo.setGoodsId(item.getGoodsId());
        vo.setGoodsName(item.getGoodsName());
        vo.setGoodsImage(item.getGoodsImage());
        vo.setUnit(item.getUnit());
        vo.setOrigin(item.getOrigin());
        vo.setNum(item.getNum());
        vo.setSinglePrice(item.getSinglePrice());
        return vo;
    }

    // ==================== 导出数据组装 ====================
    /**
     * 导出查询：先按上限校验总数，再一次性查订单、明细和用户昵称，避免 N+1。
     */
    private List<OrderExportVO> toExportList(LambdaQueryWrapper<Order> wrapper) {
        Long total = baseMapper.selectCount(wrapper);
        if (total != null && total > MAX_EXPORT_ROWS) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "导出数据超过" + MAX_EXPORT_ROWS + "条，请按条件筛选后再导出");
        }
        wrapper.orderByDesc(Order::getCreateTime).orderByDesc(Order::getId);
        List<Order> orders = baseMapper.selectList(wrapper);
        if (orders.isEmpty()) {
            return Collections.emptyList();
        }

        List<Integer> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        List<OrderItem> allItems = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds)
                .orderByAsc(OrderItem::getId));
        Map<Integer, List<OrderItem>> itemsByOrder = allItems.stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));

        Set<Integer> userIds = new HashSet<>();
        for (Order order : orders) {
            if (order.getBuyerId() != null) {
                userIds.add(order.getBuyerId());
            }
            if (order.getFarmerId() != null) {
                userIds.add(order.getFarmerId());
            }
        }
        Map<Integer, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            for (User user : users) {
                userNames.put(user.getId(), displayName(user));
            }
        }

        List<OrderExportVO> rows = new ArrayList<>(orders.size());
        for (Order order : orders) {
            List<OrderItem> items = itemsByOrder.getOrDefault(order.getId(),
                    Collections.<OrderItem>emptyList());
            rows.add(toExportVO(order, userNames.get(order.getBuyerId()),
                    userNames.get(order.getFarmerId()), items));
        }
        return rows;
    }

    private OrderExportVO toExportVO(Order order, String buyerName, String farmerName,
                                     List<OrderItem> items) {
        OrderExportVO vo = new OrderExportVO();
        vo.setOrderNo(nullToEmpty(order.getOrderNo()));
        vo.setBuyerName(nullToEmpty(buyerName));
        vo.setFarmerName(nullToEmpty(farmerName));
        vo.setTotalPrice(order.getTotalPrice());
        vo.setOrderStatusText(orderStatusText(order.getOrderStatus()));
        vo.setReceiverName(nullToEmpty(order.getReceiverName()));
        vo.setReceiverPhone(nullToEmpty(order.getReceiverPhone()));
        vo.setAddress(nullToEmpty(order.getAddress()));
        vo.setLogisticsNo(nullToEmpty(order.getLogisticsNo()));
        vo.setGoodsSummary(buildGoodsSummary(items));
        vo.setCreateTime(formatTime(order.getCreateTime()));
        vo.setPayTime(formatTime(order.getPayTime()));
        vo.setSendTime(formatTime(order.getSendTime()));
        vo.setFinishTime(formatTime(order.getFinishTime()));
        return vo;
    }

    /**
     * 商品明细列：形如「烟台红富士苹果 x2斤；土豆 x1箱」，超长时截断，避免 Excel 单元格溢出。
     */
    private String buildGoodsSummary(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (OrderItem item : items) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(nullToEmpty(item.getGoodsName())).append(" x").append(item.getNum());
            if (StrUtil.isNotBlank(item.getUnit())) {
                sb.append(item.getUnit());
            }
            if (sb.length() > MAX_SUMMARY_LENGTH) {
                sb.setLength(MAX_SUMMARY_LENGTH);
                sb.append("…");
                break;
            }
        }
        return sb.toString();
    }

    /** 订单状态码转中文文案。 */
    private String orderStatusText(Integer orderStatus) {
        if (orderStatus == null) {
            return "";
        }
        switch (orderStatus) {
            case STATUS_PENDING_PAY:
                return "待付款";
            case STATUS_PENDING_SEND:
                return "待发货";
            case STATUS_SENT:
                return "已发货";
            case STATUS_FINISHED:
                return "已完成";
            case STATUS_CANCELLED:
                return "已取消";
            default:
                return "未知状态";
        }
    }

    /** 导出时间格式化，null 返回空串。 */
    private String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(EXPORT_TIME);
    }

    /** null 转空串，避免导出 Excel 出现 null。 */
    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /** 查询农户显示名，用于订单列表展示。 */
    private String getFarmerName(Integer farmerId) {
        if (farmerId == null) {
            return null;
        }
        return displayName(userMapper.selectById(farmerId));
    }

    /** 取用户显示名：优先昵称，其次账号。 */
    private String displayName(User user) {
        if (user == null) {
            return null;
        }
        return StrUtil.isNotBlank(user.getName()) ? user.getName() : user.getUsername();
    }

    /** 取商品显示名，缺失时返回“该商品”。 */
    private String goodsName(CartVO item) {
        return StrUtil.isBlank(item.getGoodsName()) ? "该商品" : "商品【" + item.getGoodsName() + "】";
    }

    /**
     * LIKE 转义：用 ! 作为转义符，避免订单号搜索里的 % / _ 变成通配符。
     */
    private String escapeLike(String keyword) {
        String value = StrUtil.trim(keyword);
        if (StrUtil.isEmpty(value)) {
            return null;
        }
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    /** 校验订单状态筛选值只能是 0—4。 */
    private void checkOrderStatusFilter(Integer orderStatus) {
        if (orderStatus != null && (orderStatus < STATUS_PENDING_PAY || orderStatus > STATUS_CANCELLED)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "订单状态只能是0-4");
        }
    }

    /** 页码兜底：小于 1 时按第 1 页。 */
    private int normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    /** 每页条数兜底：默认 10，最大 100。 */
    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }
}
