<template>
  <div class="kpi-group">
    <div v-for="(item, index) in items" :key="index" class="kpi-item">
      <div class="kpi-icon" :style="{ background: item.bgColor || 'rgba(42, 92, 130, 0.1)' }">
        <el-icon :size="24" :color="item.iconColor || '#2A5C82'">
          <component :is="item.icon" />
        </el-icon>
      </div>
      <div class="kpi-content">
        <div class="kpi-value">{{ item.value }}</div>
        <div class="kpi-label">{{ item.label }}</div>
        <div v-if="item.trend !== undefined" class="kpi-trend" :class="{ up: item.trend > 0, down: item.trend < 0 }">
          <el-icon v-if="item.trend > 0"><Top /></el-icon>
          <el-icon v-else-if="item.trend < 0"><Bottom /></el-icon>
          <span>{{ Math.abs(item.trend) }}%</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { Top, Bottom } from "@element-plus/icons-vue";

defineProps({
  items: {
    type: Array,
    default: () => [],
  },
});
</script>

<style scoped lang="scss">
.kpi-group {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: var(--spacing-md);
}

.kpi-item {
  background: var(--color-white);
  border-radius: var(--radius-lg);
  padding: var(--spacing-lg);
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  box-shadow: var(--shadow-card);
  transition: all 0.2s;

  &:hover {
    box-shadow: var(--shadow-hover);
    transform: translateY(-2px);
  }
}

.kpi-icon {
  width: 56px;
  height: 56px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.kpi-content {
  flex: 1;
}

.kpi-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-text-primary);
  line-height: 1.2;
  margin-bottom: 4px;
}

.kpi-label {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}

.kpi-trend {
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 2px;

  &.up {
    color: var(--color-success);
  }

  &.down {
    color: var(--color-danger);
  }
}
</style>
