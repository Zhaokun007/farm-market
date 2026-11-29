package com.example.farm.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.NumberFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单 Excel 导出 VO，字段顺序即 Excel 列顺序。
 *
 * <p>时间统一转成字符串，避免 EasyExcel 在不同 JDK 下对 LocalDateTime 的格式差异。</p>
 */
@Data
@ColumnWidth(18)
public class OrderExportVO {

    @ExcelProperty(value = "订单号", index = 0)
    @ColumnWidth(26)
    private String orderNo;

    @ExcelProperty(value = "买家", index = 1)
    private String buyerName;

    @ExcelProperty(value = "农户", index = 2)
    private String farmerName;

    @ExcelProperty(value = "订单金额(元)", index = 3)
    @ColumnWidth(14)
    @NumberFormat("0.00")
    private BigDecimal totalPrice;

    @ExcelProperty(value = "订单状态", index = 4)
    @ColumnWidth(12)
    private String orderStatusText;

    @ExcelProperty(value = "收货人", index = 5)
    @ColumnWidth(12)
    private String receiverName;

    @ExcelProperty(value = "联系电话", index = 6)
    @ColumnWidth(16)
    private String receiverPhone;

    @ExcelProperty(value = "收货地址", index = 7)
    @ColumnWidth(40)
    private String address;

    @ExcelProperty(value = "物流单号", index = 8)
    @ColumnWidth(20)
    private String logisticsNo;

    @ExcelProperty(value = "商品明细", index = 9)
    @ColumnWidth(40)
    private String goodsSummary;

    @ExcelProperty(value = "下单时间", index = 10)
    @ColumnWidth(20)
    private String createTime;

    @ExcelProperty(value = "付款时间", index = 11)
    @ColumnWidth(20)
    private String payTime;

    @ExcelProperty(value = "发货时间", index = 12)
    @ColumnWidth(20)
    private String sendTime;

    @ExcelProperty(value = "完成时间", index = 13)
    @ColumnWidth(20)
    private String finishTime;
}
