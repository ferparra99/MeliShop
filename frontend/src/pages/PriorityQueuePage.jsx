import { useEffect, useState } from 'react'
import { Table, Card, Typography, Space, Tooltip, App, Empty } from 'antd'
import { FireOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import { useNavigate } from 'react-router-dom'
import { questionsApi } from '../api/client'
import { PriorityBadge } from '../components/PriorityBadge'
import { QuestionStatusTag } from '../components/StatusTag'
import { ReplyModal } from '../components/ReplyModal'

dayjs.extend(relativeTime)

const { Text, Paragraph } = Typography

export function PriorityQueuePage({ sellerId }) {
  const navigate = useNavigate()
  const { message } = App.useApp()
  const [questions, setQuestions] = useState([])
  const [loading, setLoading] = useState(false)
  const [replyTarget, setReplyTarget] = useState(null)

  const fetchQuestions = async () => {
    setLoading(true)
    try {
      const data = await questionsApi.getUnresolved(sellerId)
      setQuestions(data)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchQuestions() }, [sellerId])

  const columns = [
    {
      title: 'Priority',
      key: 'priority',
      width: 140,
      render: (_, r) => <PriorityBadge priority={r.priority} score={r.priorityScore} />,
      sorter: (a, b) => b.priorityScore - a.priorityScore,
      defaultSortOrder: 'ascend',
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 110,
      render: s => <QuestionStatusTag status={s} />,
    },
    {
      title: 'Buyer',
      dataIndex: 'buyerName',
      width: 130,
      render: (name, r) => (
        <div>
          <div style={{ fontWeight: 500 }}>{name}</div>
          {r.referencedProductName && (
            <Text type="secondary" style={{ fontSize: 11 }}>Re: {r.referencedProductName}</Text>
          )}
        </div>
      ),
    },
    {
      title: 'Question',
      dataIndex: 'text',
      render: (text, r) => (
        <Tooltip title={text}>
          <Paragraph
            ellipsis={{ rows: 2 }}
            style={{ margin: 0, cursor: 'pointer' }}
            onClick={() => navigate(`/orders/${r.orderId}`)}
          >
            {text}
          </Paragraph>
        </Tooltip>
      ),
    },
    {
      title: 'Order',
      dataIndex: 'orderId',
      width: 90,
      render: id => <a onClick={() => navigate(`/orders/${id}`)}>#{id}</a>,
    },
    {
      title: 'Waiting',
      dataIndex: 'createdAt',
      width: 110,
      render: d => (
        <Tooltip title={dayjs(d).format('MMM D, YYYY HH:mm')}>
          <Text type={dayjs().diff(dayjs(d), 'hour') > 24 ? 'danger' : 'secondary'}>
            {dayjs(d).fromNow()}
          </Text>
        </Tooltip>
      ),
    },
    {
      title: 'Action',
      width: 90,
      render: (_, r) => <a onClick={() => setReplyTarget(r)}>Reply</a>,
    },
  ]

  const criticalCount = questions.filter(q => q.priority === 'CRITICAL').length
  const highCount = questions.filter(q => q.priority === 'HIGH').length

  return (
    <div style={{ padding: 24 }}>
      <Card
        title={
          <Space>
            <FireOutlined style={{ color: '#ff4d4f' }} />
            <span>Unresolved Questions — Priority Queue</span>
            {criticalCount > 0 && <Text type="danger" style={{ fontSize: 13 }}>{criticalCount} critical</Text>}
            {highCount > 0 && <Text style={{ fontSize: 13, color: '#fa8c16' }}>· {highCount} high</Text>}
          </Space>
        }
      >
        {questions.length === 0 && !loading ? (
          <Empty description="No unresolved questions — all caught up!" />
        ) : (
          <Table
            rowKey="id"
            dataSource={questions}
            columns={columns}
            loading={loading}
            pagination={{ pageSize: 15 }}
            rowClassName={r =>
              r.priority === 'CRITICAL' ? 'row-critical' :
              r.priority === 'HIGH' ? 'row-high' : ''
            }
          />
        )}
      </Card>

      <ReplyModal
        question={replyTarget}
        onClose={() => setReplyTarget(null)}
        onReplied={updated => {
          setQuestions(qs => qs.filter(q => q.id !== updated.id))
          setReplyTarget(null)
          message.success('Question resolved')
        }}
      />
    </div>
  )
}
