import { useCallback, useEffect, useRef, useState } from 'react'
import { Card, Form, Input, Select, InputNumber, Button, Typography, App, Divider, Row, Col, Empty } from 'antd'
import { PlusOutlined, DeleteOutlined, ArrowLeftOutlined, ShoppingCartOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { ordersApi, productsApi } from '../api/client'

const { Text, Title } = Typography

export function CreateOrderPage({ sellerId, email, role }) {
  const navigate = useNavigate()
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [products, setProducts] = useState([])
  const [loadingProducts, setLoadingProducts] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [itemsData, setItemsData] = useState([])
  const nextId = useRef(0)

  useEffect(() => {
    setLoadingProducts(true)
    productsApi.getBySeller(sellerId)
      .then(list => {
        setProducts(list)
        if (list.length > 0) {
          const first = { uid: nextId.current++, productId: list[0].id, quantity: 1 }
          setItemsData([first])
        }
      })
      .catch(() => message.error('Failed to load products'))
      .finally(() => setLoadingProducts(false))
  }, [sellerId])

  const handleFieldChange = useCallback((uid, field, value) => {
    setItemsData(prev => prev.map(item =>
      item.uid === uid ? { ...item, [field]: value } : item
    ))
  }, [])

  const handleAddItem = useCallback(() => {
    const newItem = { uid: nextId.current++, productId: products[0]?.id, quantity: 1 }
    setItemsData(prev => [...prev, newItem])
  }, [products])

  const handleRemoveItem = useCallback((uid) => {
    setItemsData(prev => prev.filter(item => item.uid !== uid))
  }, [])

  const handleSubmit = async (values) => {
    setSubmitting(true)
    try {
      const order = await ordersApi.create(sellerId, {
        buyerName: values.buyerName,
        buyerEmail: values.buyerEmail,
        items: itemsData.map(item => ({
          productId: item.productId,
          quantity: item.quantity,
        })),
      })
      message.success(`Order #${order.id} created successfully`)
      navigate(`/orders/${order.id}`)
    } catch (e) {
      message.error(e.response?.data?.error || 'Failed to create order')
    } finally {
      setSubmitting(false)
    }
  }

  const productOptions = products.map(p => ({
    value: p.id,
    label: `${p.name} — $${p.basePrice.toFixed(2)}`,
  }))

  return (
    <div className="create-order-wrapper">
      <Button
        icon={<ArrowLeftOutlined />}
        onClick={() => navigate('/')}
        className="back-btn"
      >
        Back to Orders
      </Button>

      <Card
        className="create-order-card"
        title={
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <ShoppingCartOutlined style={{ fontSize: 20, color: '#1677ff' }} />
            <Title level={4} style={{ margin: 0 }}>Create New Order</Title>
          </div>
        }
      >
        {loadingProducts ? (
          <div className="loading-products">Loading available products...</div>
        ) : products.length === 0 ? (
          <Empty description="No products available for this seller" />
        ) : (
          <Form
            form={form}
            layout="vertical"
            onFinish={handleSubmit}
          >
            <Row gutter={24}>
              <Col xs={24} md={12}>
                <Form.Item
                  name="buyerName"
                  label="Buyer Name"
                  rules={[{ required: true, message: 'Buyer name is required' }]}
                  style={{ marginBottom: 20 }}
                >
                  <Input placeholder="e.g. John Doe" size="large" />
                </Form.Item>
              </Col>

              <Col xs={24} md={12}>
                <Form.Item
                  name="buyerEmail"
                  label="Buyer Email"
                  initialValue={role === 'BUYER' ? email : ''}
                  rules={[
                    { required: true, message: 'Buyer email is required' },
                    { type: 'email', message: 'Invalid email format' },
                  ]}
                  style={{ marginBottom: 20 }}
                >
                  <Input
                    placeholder="e.g. john@email.com"
                    size="large"
                    disabled={role === 'BUYER'}
                  />
                </Form.Item>
              </Col>
            </Row>

            <Divider orientation="left" style={{ fontSize: 13 }}>
              Items
              <Text style={{ fontSize: 12, fontWeight: 400, marginLeft: 8, color: '#888' }}>
                ({products.length} products available)
              </Text>
            </Divider>

            <div style={{ marginBottom: 8 }}>
              {itemsData.length === 0 && (
                <div style={{ textAlign: 'center', padding: '24px 0', color: '#999' }}>
                  <Text type="secondary">No items yet — click "Add Item" below</Text>
                </div>
              )}

              {itemsData.map(item => {
                const product = products.find(p => p.id === item.productId)
                const lineTotal = product && item.quantity
                  ? (product.basePrice * item.quantity).toFixed(2)
                  : null

                return (
                  <div key={item.uid} className="item-row">
                    <div className="item-field">
                      <Select
                        value={item.productId}
                        placeholder="Select a product..."
                        options={productOptions}
                        showSearch
                        size="large"
                        onChange={val => handleFieldChange(item.uid, 'productId', val)}
                        filterOption={(input, option) =>
                          option.label.toLowerCase().includes(input.toLowerCase())
                        }
                        style={{ width: '100%' }}
                      />
                    </div>

                    <div className="item-qty">
                      <InputNumber
                        value={item.quantity}
                        min={1}
                        placeholder="Qty"
                        size="large"
                        style={{ width: '100%' }}
                        onChange={val => handleFieldChange(item.uid, 'quantity', val)}
                      />
                    </div>

                    {lineTotal && (
                      <div className="item-total">${lineTotal}</div>
                    )}

                    {itemsData.length > 1 && (
                      <Button
                        type="text"
                        danger
                        icon={<DeleteOutlined />}
                        onClick={() => handleRemoveItem(item.uid)}
                        className="item-remove"
                      />
                    )}
                  </div>
                )
              })}

              <Button
                type="dashed"
                onClick={handleAddItem}
                icon={<PlusOutlined />}
                block
                className="add-item-btn"
              >
                Add Item
              </Button>
            </div>

            <Button
              type="primary"
              htmlType="submit"
              size="large"
              block
              loading={submitting}
              className="submit-btn"
            >
              Create Order
            </Button>
          </Form>
        )}
      </Card>
    </div>
  )
}
