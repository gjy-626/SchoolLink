<template>
  <div class="page-container">
    <h2 class="section-title" style="padding: var(--spacing-lg) var(--spacing-md) 0;">通知公告</h2>
    <div style="padding: var(--spacing-md);">
      <div v-loading="loading">
        <div v-for="notice in noticeList" :key="notice.id" class="card notice-item" @click="handleNoticeClick(notice)">
          <div class="notice-header">
            <h3 class="notice-title">{{ notice.title }}</h3>
            <span v-if="!notice.read_at" class="unread-dot"></span>
          </div>
          <p class="notice-content text-ellipsis-2">{{ notice.content }}</p>
          <div class="notice-footer">
            <span class="notice-time">{{ formatDate(notice.published_at) }}</span>
            <span v-if="notice.receipt_status === 'confirmed'" class="tag tag-success">已回执</span>
            <span v-else class="tag tag-warning">待回执</span>
          </div>
        </div>
        <el-empty v-if="!loading && noticeList.length === 0" description="暂无通知" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { noticeApi } from "@/api/notice";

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

const handleNoticeClick = async (notice) => {
  try {
    await ElMessageBox.alert(notice.content, notice.title, {
      confirmButtonText: "确定",
    });

    if (!notice.read_at) {
      await noticeApi.markRead(notice.id);
      notice.read_at = new Date().toISOString();
      notice.receipt_status = "confirmed";
    }
  } catch {
    // 用户取消
  }
};

const formatDate = (date) => {
  if (!date) return "-";
  return new Date(date).toLocaleDateString();
};

onMounted(() => {
  loadNotices();
});
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.section-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.card {
  background: white;
  border-radius: var(--radius-lg);
  padding: var(--spacing-md);
  box-shadow: var(--shadow-card);
}

.notice-item {
  margin-bottom: var(--spacing-md);
  cursor: pointer;
  transition: box-shadow 0.2s;

  &:hover {
    box-shadow: var(--shadow-hover);
  }
}

.notice-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.notice-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
  flex: 1;
}

.unread-dot {
  width: 8px;
  height: 8px;
  background: var(--color-danger);
  border-radius: 50%;
  flex-shrink: 0;
}

.notice-content {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 12px 0;
  line-height: 1.6;
}

.notice-footer {
  display: flex;
  align-items: center;
  gap: 12px;
}

.notice-time {
  flex: 1;
  font-size: 13px;
  color: var(--color-text-secondary);
}
</style>
