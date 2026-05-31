<template>
  <div class="page-container">
    <h1 class="page-title">通知管理</h1>
    <DataCard>
      <el-table :data="noticeList" stripe v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="200" />
        <el-table-column prop="published_at" label="发布时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.published_at) }}
          </template>
        </el-table-column>
        <el-table-column label="发送情况" width="150">
          <template #default="{ row }">
            <span>{{ row.read_count || 0 }} / {{ row.recipient_count || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button type="primary" link size="small">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </DataCard>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { ElMessage } from "element-plus";
import { noticeApi } from "@/api/notice";
import DataCard from "@/components/common/DataCard.vue";

const loading = ref(false);
const noticeList = ref([]);

const loadNotices = async () => {
  try {
    loading.value = true;
    noticeList.value = await noticeApi.getList();
  } catch (error) {
    ElMessage.error("加载通知列表失败");
  } finally {
    loading.value = false;
  }
};

const formatDate = (date) => {
  if (!date) return "-";
  return new Date(date).toLocaleString();
};

onMounted(() => {
  loadNotices();
});
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}
</style>
