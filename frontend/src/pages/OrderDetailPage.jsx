import { useEffect, useState } from 'react'
import { Card, Descriptions, Table, Tag, Typography, Button, Space, Empty, App, Collapse, Avatar, Modal, Input } from 'antd'
import { ArrowLeftOutlined, MessageOutlined, CheckCircleOutlined, UserOutlined, SendOutlined, CommentOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import { useNavigate, useParams } from 'react-router-dom'
import { ordersApi, questionsApi } from '../api/client'
import { OrderStatusTag, QuestionStatusTag } from '../components/StatusTag'
import { PriorityBadge } from '../components/PriorityBadge'
import { ReplyModal } from '../components/ReplyModal'

dayjs.extend(relativeTime)

const { Text, Title } = Typography

const TRANSITIONS = {
  NEW: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PROCESSING', 'CANCELLED'],
  PROCESSING: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
}

export function OrderDetailPage({ role }) {
  const { id } = useParams()
  const navigate = useNavigate()
  const { message } = App.useApp()
  const [order, setOrder] = useState(null)
  const [questions, setQuestions] = useState([])
  const [loading, setLoading] = useState(true)
  const [replyTarget, setReplyTarget] = useState(null)
  const [confirmTarget, setConfirmTarget] = useState(null)
  const [newQuestionText, setNewQuestionText] = useState('')
  const [submittingQuestion, setSubmittingQuestion] = useState(false)

  useEffect(() => {
    if (!id) return
    setLoading(true)
    ordersApi.getById(Number(id))
      .then(o => {
        setOrder(o)
        return questionsApi.getByOrder(o.id)
      })
      .then(setQuestions)
      .catch(() => message.error('Order not found'))
      .finally(() => setLoading(false))
  }, [id])

  const handleStatusChange = async (status) => {
    if (!order) return
    try {
      const updated = await ordersApi.updateStatus(order.id, status)
      setOrder(updated)
      message.success(`Order status updated to ${status}`)
    } catch (e) {
      message.error(e.response?.data?.error || 'Invalid status transition')
    }
  }

  const handleAddQuestion = async () => {
    if (!newQuestionText.trim()) return
    setSubmittingQuestion(true)
    try {
      const saved = await questionsApi.create(order.id, {
        text: newQuestionText.trim(),
        buyerName: order.buyerName,
      })
      setQuestions(prev => [saved, ...prev])
      setNewQuestionText('')
      message.success('Question submitted')
    } catch (e) {
      message.error('Failed to submit question')
    } finally {
      setSubmittingQuestion(false)
    }
  }

  const itemColumns = [
    {
      title: 'Product', dataIndex: 'productName', render: (n, r) => (
        <div>
          <div>{n}</div>
          <Text type="secondary" style={{ fontSize: 12 }}>{r.productCategory}</Text>
        </div>
      )
    },
    { title: 'Qty', dataIndex: 'quantity', width: 60, align: 'center' },
    { title: 'Unit Price', dataIndex: 'unitPrice', width: 110, align: 'right', render: v => `$${v.toFixed(2)}` },
    { title: 'Subtotal', dataIndex: 'subtotal', width: 110, align: 'right', render: v => <Text strong>${v.toFixed(2)}</Text> },
  ]

  if (loading || !order) return <div style={{ padding: 24 }}>Loading...</div>

  const nextStatuses = TRANSITIONS[order.status] || []
  const openQuestions = questions.filter(q => q.status !== 'RESOLVED')

  return (
    <div style={{ padding: 24, maxWidth: 1000, margin: '0 auto' }}>
      <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/')} style={{ marginBottom: 16 }}>
        Back to Orders
      </Button>

      <Card
        title={
          <Space>
            <Title level={4} style={{ margin: 0 }}>Order #{order.id}</Title>
            <OrderStatusTag status={order.status} />
            {openQuestions.length > 0 && (
              <Tag color="orange" icon={<MessageOutlined />}>
                {openQuestions.length} open question{openQuestions.length > 1 ? 's' : ''}
              </Tag>
            )}
          </Space>
        }
        extra={
          nextStatuses.length > 0 && (
            <Space>
              <Text type="secondary">Move to:</Text>
              {nextStatuses.filter(s => role !== 'BUYER' || s === 'CANCELLED').map(s => (
                <Button
                  key={s}
                  size="small"
                  type={s === 'CANCELLED' ? 'default' : 'primary'}
                  danger={s === 'CANCELLED'}
                  onClick={() => setConfirmTarget(s)}
                >
                  {s}
                </Button>
              ))}
            </Space>
          )
        }
      >
        <Descriptions column={2} size="small">
          <Descriptions.Item label="Buyer">{order.buyerName}</Descriptions.Item>
          <Descriptions.Item label="Email">{order.buyerEmail}</Descriptions.Item>
          <Descriptions.Item label="Date">{dayjs(order.createdAt).format('MMM D, YYYY HH:mm')}</Descriptions.Item>
          <Descriptions.Item label="Total"><Text strong>${order.total.toFixed(2)}</Text></Descriptions.Item>
        </Descriptions>
      </Card>

      <Card title="Order Items" style={{ marginTop: 16 }}>
        <Table
          rowKey="id"
          dataSource={order.items}
          columns={itemColumns}
          pagination={false}
          size="small"
          summary={() => (
            <Table.Summary.Row>
              <Table.Summary.Cell index={0} colSpan={3} align="right">
                <Text strong>Total</Text>
              </Table.Summary.Cell>
              <Table.Summary.Cell index={1} align="right">
                <Text strong>${order.total.toFixed(2)}</Text>
              </Table.Summary.Cell>
            </Table.Summary.Row>
          )}
        />
      </Card>

      <Card
        title={<Space><MessageOutlined /><span>Buyer Questions ({questions.length})</span></Space>}
        style={{ marginTop: 16 }}
      >
        {questions.length === 0 ? (
          <Empty description="No questions for this order" image={Empty.PRESENTED_IMAGE_SIMPLE} />
        ) : (
          <Collapse
            items={questions.map(q => ({
              key: q.id,
              label: (
                <Space wrap>
                  <PriorityBadge priority={q.priority} score={q.priorityScore} />
                  <QuestionStatusTag status={q.status} />
                  <Text strong>{q.buyerName}</Text>
                  <Text type="secondary" style={{ fontSize: 12 }}>{dayjs(q.createdAt).fromNow()}</Text>
                  {q.referencedProductName && <Tag>{q.referencedProductName}</Tag>}
                </Space>
              ),
              children: (
                <div>
                  <div style={{ background: '#fafafa', padding: 12, borderRadius: 6, marginBottom: 12 }}>
                    <Space>
                      <Avatar icon={<UserOutlined />} size="small" />
                      <Text>{q.text}</Text>
                    </Space>
                  </div>
                  {q.answer ? (
                    <div style={{ background: '#e6f4ff', padding: 12, borderRadius: 6 }}>
                      <Space>
                        <CheckCircleOutlined style={{ color: '#52c41a' }} />
                        <div>
                          <Text strong>Your reply</Text>
                          <Text type="secondary" style={{ fontSize: 12, marginLeft: 8 }}>
                            {dayjs(q.answer.answeredAt).format('MMM D, YYYY HH:mm')}
                          </Text>
                          <div>{q.answer.text}</div>
                        </div>
                      </Space>
                    </div>
                  ) : role === 'SELLER' ? (
                    <Button type="primary" size="small" onClick={() => setReplyTarget(q)}>Reply</Button>
                  ) : null}
                </div>
              ),
            }))}
          />
        )}
      </Card>

      <Card
        title={<Space><CommentOutlined /><span>Ask a Question</span></Space>}
        style={{ marginTop: 16 }}
      >
        <div style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
          <Input.TextArea
            value={newQuestionText}
            onChange={e => setNewQuestionText(e.target.value)}
            placeholder="Write your question about this order..."
            rows={2}
            style={{ flex: 1 }}
          />
          <Button
            type="primary"
            icon={<SendOutlined />}
            onClick={handleAddQuestion}
            loading={submittingQuestion}
            disabled={!newQuestionText.trim()}
            style={{ alignSelf: 'flex-end' }}
          >
            Ask
          </Button>
        </div>
      </Card>

      <Modal
        title="Confirm Status Change"
        open={!!confirmTarget}
        onOk={() => {
          handleStatusChange(confirmTarget)
          setConfirmTarget(null)
        }}
        onCancel={() => setConfirmTarget(null)}
        okText="Confirm"
        cancelText="Cancel"
        okButtonProps={{ danger: confirmTarget === 'CANCELLED' }}
      >
        <p>
          Are you sure you want to change this order from{' '}
          <strong>{order?.status}</strong> to <strong>{confirmTarget}</strong>?
        </p>
      </Modal>

      <ReplyModal
        question={replyTarget}
        onClose={() => setReplyTarget(null)}
        onReplied={updated => {
          setQuestions(qs => qs.map(q => q.id === updated.id ? updated : q))
          setReplyTarget(null)
        }}
      />
    </div>
  )
}
