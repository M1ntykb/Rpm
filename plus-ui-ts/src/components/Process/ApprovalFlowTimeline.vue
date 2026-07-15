<template>
  <div class="approval-flow">
    <div
      v-for="(node, idx) in nodes"
      :key="idx"
      class="flow-node"
      :class="{ 'is-active': node.active, 'is-done': node.done, 'is-reject': node.reject }"
    >
      <div class="flow-node__rail">
        <div class="flow-node__dot">
          <el-icon v-if="node.done"><Check /></el-icon>
          <el-icon v-else-if="node.reject"><Close /></el-icon>
          <el-icon v-else-if="node.active"><Loading /></el-icon>
          <div v-else class="flow-node__dot--empty"></div>
        </div>
        <div v-if="idx < nodes.length - 1" class="flow-node__line"></div>
      </div>
      <div class="flow-node__content">
        <div class="flow-node__name">{{ node.name }}</div>
        <div v-if="node.assignee" class="flow-node__assignee">{{ node.assignee }}</div>
        <div v-if="node.message" class="flow-node__message">{{ node.message }}</div>
        <div v-if="node.time" class="flow-node__time">{{ node.time }}</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { Check, Close, Loading } from '@element-plus/icons-vue';

export interface ApprovalFlowNode {
  name: string;
  assignee?: string;
  time?: string;
  message?: string;
  active?: boolean;
  done?: boolean;
  reject?: boolean;
}

defineProps<{
  nodes: ApprovalFlowNode[];
}>();
</script>

<style lang="scss" scoped>
.approval-flow {
  padding: 8px 0;
}

.flow-node {
  display: flex;
  align-items: flex-start;
  gap: 12px;

  &__rail {
    display: flex;
    flex-direction: column;
    align-items: center;
    width: 28px;
    flex-shrink: 0;
  }

  &__dot {
    width: 28px;
    height: 28px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--border-light, #e2e8f0);
    color: var(--text-muted, #94a3b8);
    z-index: 1;

    &--empty {
      width: 10px;
      height: 10px;
      border-radius: 50%;
      background: var(--border-medium, #cbd5e1);
    }
  }

  &.is-done &__dot {
    background: var(--semantic-success, #10b981);
    color: #fff;
  }

  &.is-reject &__dot {
    background: var(--semantic-danger, #ef4444);
    color: #fff;
  }

  &.is-active &__dot {
    background: var(--brand-primary, #4361ee);
    color: #fff;
    box-shadow: 0 0 0 4px rgba(67, 97, 238, 0.2);
    animation: pulse 1.5s infinite;
  }

  &__line {
    width: 2px;
    flex: 1;
    min-height: 24px;
    background: var(--border-light, #e2e8f0);
    margin: 4px 0;
  }

  &.is-done &__line {
    background: var(--semantic-success, #10b981);
  }

  &__content {
    padding-bottom: 20px;
    flex: 1;
  }

  &__name {
    font-weight: 600;
    font-size: 14px;
    color: var(--text-primary, #1e293b);
  }

  &__assignee {
    font-size: 12px;
    color: var(--text-secondary, #64748b);
    margin-top: 2px;
  }

  &__message {
    font-size: 12px;
    color: var(--text-secondary, #64748b);
    margin-top: 4px;
    padding: 6px 10px;
    background: var(--bg-elevated, #f8fafc);
    border-radius: 6px;
  }

  &__time {
    font-size: 12px;
    color: var(--text-muted, #94a3b8);
    margin-top: 4px;
  }
}

@keyframes pulse {
  0%,
  100% {
    box-shadow: 0 0 0 4px rgba(67, 97, 238, 0.2);
  }
  50% {
    box-shadow: 0 0 0 8px rgba(67, 97, 238, 0.1);
  }
}
</style>
