import { Tag } from 'antd'

const orderColors = {
  NEW: 'blue',
  CONFIRMED: 'cyan',
  PROCESSING: 'orange',
  SHIPPED: 'purple',
  DELIVERED: 'green',
  CANCELLED: 'red',
}

const questionColors = {
  OPEN: 'red',
  IN_PROGRESS: 'orange',
  RESOLVED: 'green',
}

export function OrderStatusTag({ status }) {
  return <Tag color={orderColors[status]}>{status}</Tag>
}

export function QuestionStatusTag({ status }) {
  return <Tag color={questionColors[status]}>{status.replace('_', ' ')}</Tag>
}
