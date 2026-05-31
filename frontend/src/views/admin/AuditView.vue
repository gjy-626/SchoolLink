<template>
  <div class="page-container">
    <h1 class="page-title">审计日志</h1>
    <DataCard title="操作日志">
      <el-table :data="logs" stripe v-loading="loading">
        <el-table-column prop="created_at" label="时间" width="180" :formatter="fmtDate" />
        <el-table-column prop="operator_name" label="操作人" width="120" />
        <el-table-column prop="module_code" label="模块" width="120" />
        <el-table-column prop="action_desc" label="操作" min-width="200" />
        <el-table-column prop="result" label="结果" width="100">
          <template #default="{ row }">
            <el-tag :type="row.result === 'success' ? 'success' : 'danger'" size="small">
              {{ row.result === 'success' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && logs.length === 0" description="暂无操作日志" />
    </DataCard>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { auditApi } from "@/api/audit";
import DataCard from "@/components/common/DataCard.vue";

const logs = ref([]);
const loading = ref(false);

const fmtDate = (_row, _col, val) => {
  if (!val) return "-";
  return new Date(val).toLocaleString("zh-CN");
};

onMounted(async () => {
  loading.value = true;
  try {
    logs.value = await auditApi.getLogs();
  } catch { /* */ }
  finally { loading.value = false; }
});
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}
</style>
