<script setup>
import AfterSaleManage from '@/components/afterSale/AfterSaleManage.vue'
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">售后处理</h1>
        <p class="admin-page__desc">
          处理买家针对自己商品订单提交的售后申请；拒绝时需填写处理说明，买家在订单页可看到处理结果。
        </p>
      </div>
    </header>

    <AfterSaleManage role="farmer" />
  </div>
</template>
