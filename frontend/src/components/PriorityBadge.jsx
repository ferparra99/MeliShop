import { Tag } from 'antd'

const config = {
  CRITICAL: { color: 'red', label: 'Critical' },
  HIGH: { color: 'orange', label: 'High' },
  MEDIUM: { color: 'blue', label: 'Medium' },
  LOW: { color: 'green', label: 'Low' },
}

export function PriorityBadge({ priority, score }) {
  const { color, label } = config[priority]
  return (
    <Tag color={color} style={{ fontWeight: 600 }}>
      {label}{score !== undefined ? ` (${score.toFixed(0)})` : ''}
    </Tag>
  )
}
