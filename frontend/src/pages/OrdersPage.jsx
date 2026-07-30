import { useEffect, useState } from 'react'
import { Table, Input, Select, DatePicker, Space, Card, Badge, Typography, Row, Col, Statistic, Tooltip } from 'antd'
import { SearchOutlined, ShoppingOutlined, MessageOutlined, DollarOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { ordersApi } from '../api/client'
import { OrderStatusTag } from '../components/StatusTag'
import { useNavigate } from 'react-router-dom'

const { RangePicker } = DatePicker
const { Text } = Typography

const STATUS_OPTIONS = ['NEW', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED']

export function OrdersPage({ sellerId, email, role }) {
  const navigate = useNavigate()
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(false)
  const [filters, setFilters] = useState({})

  const fetchOrders = async (f = filters) => {
    setLoading(true)
    try {
      const data = await ordersApi.getAll({ sellerId, email, ...f })
      setOrders(data)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchOrders() }, [sellerId, email])

  const totalRevenue = orders.reduce((s, o) => s + o.total, 0)
  const openQuestions = orders.reduce((s, o) => s + o.openQuestions, 0)

  const columns = [
    {
      title: 'Order #',
      dataIndex: 'id',
      width: 90,
      sorter: (a, b) => a.id - b.id,
      render: (id) => <Text strong>#{id}</Text>,
    },
    {
      title: 'Buyer',
      key: 'buyer',
      sorter: (a, b) => a.buyerName.localeCompare(b.buyerName),
      render: (_, r) => (
        <div>
          <div style={{ fontWeight: 500 }}>{r.buyerName}</div>
          <Text type="secondary" style={{ fontSize: 12 }}>{r.buyerEmail}</Text>
        </div>
      ),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 130,
      sorter: (a, b) => a.status.localeCompare(b.status),
      render: (s) => <OrderStatusTag status={s} />,
    },
    {
      title: 'Date',
      dataIndex: 'createdAt',
      width: 160,
      defaultSortOrder: 'descend',
      render: (d) => dayjs(d).format('MMM D, YYYY HH:mm'),
      sorter: (a, b) => dayjs(a.createdAt).unix() - dayjs(b.createdAt).unix(),
    },
    {
      title: 'Items',
      dataIndex: 'itemCount',
      width: 70,
      align: 'center',
      sorter: (a, b) => a.itemCount - b.itemCount,
    },
    {
      title: 'Total',
      dataIndex: 'total',
      width: 110,
      align: 'right',
      render: (v) => <Text strong>${v.toFixed(2)}</Text>,
      sorter: (a, b) => a.total - b.total,
    },
    {
      title: 'Questions',
      dataIndex: 'openQuestions',
      width: 100,
      align: 'center',
      sorter: (a, b) => a.openQuestions - b.openQuestions,
      render: (v) =>
        v > 0 ? (
          <Tooltip title={`${v} open question${v > 1 ? 's' : ''}`}>
            <Badge count={v} color="#fa8c16" />
          </Tooltip>
        ) : (
          <Text type="secondary">—</Text>
        ),
    },
  ]

  return (
    <div style={{ padding: '24px' }}>
      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={8}>
          <Card>
            <Statistic title="Total Orders" value={orders.length} prefix={<ShoppingOutlined />} />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic title="Revenue" value={totalRevenue} precision={2} prefix={<DollarOutlined />} />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic
              title="Open Questions"
              value={openQuestions}
              prefix={<MessageOutlined />}
              valueStyle={openQuestions > 0 ? { color: '#fa8c16' } : undefined}
            />
          </Card>
        </Col>
      </Row>

      <Card style={{ marginBottom: 16 }}>
        <Space wrap>
          <Input
            placeholder="Search buyer name or email"
            prefix={<SearchOutlined />}
            style={{ width: 240 }}
            allowClear
            onChange={e => {
              const buyer = e.target.value || undefined
              const updated = { ...filters, buyer }
              setFilters(updated)
              fetchOrders(updated)
            }}
          />
          <Select
            placeholder="Filter by status"
            allowClear
            style={{ width: 180 }}
            onChange={status => {
              const updated = { ...filters, status }
              setFilters(updated)
              fetchOrders(updated)
            }}
          >
            {STATUS_OPTIONS.map(s => (
              <Select.Option key={s} value={s}>{s}</Select.Option>
            ))}
          </Select>
          <RangePicker
            onChange={dates => {
              const updated = {
                ...filters,
                dateFrom: dates?.[0]?.format('YYYY-MM-DD'),
                dateTo: dates?.[1]?.format('YYYY-MM-DD'),
              }
              setFilters(updated)
              fetchOrders(updated)
            }}
          />
        </Space>
      </Card>

      <Card>
        <Table
          rowKey="id"
          dataSource={orders}
          columns={columns}
          loading={loading}
          onRow={record => ({
            onClick: () => navigate(`/orders/${record.id}`),
            style: { cursor: 'pointer' },
          })}
          pagination={{ pageSize: 10, showSizeChanger: false }}
          rowClassName={record => record.openQuestions > 0 ? 'row-has-questions' : ''}
        />
      </Card>
    </div>
  )
}
