import { useState } from 'react'
import { Card, Input, Button, Typography, App, Space, Alert } from 'antd'
import { MailOutlined, ShopOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { authApi } from '../api/client'

const { Title, Text } = Typography

export function LoginPage({ onLogin }) {
  const navigate = useNavigate()
  const { message } = App.useApp()
  const [email, setEmail] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const handleSubmit = async () => {
    if (!email.trim()) return
    setLoading(true)
    setError('')
    try {
      const result = await authApi.identify(email.trim())
      onLogin({ email: result.email, role: result.role, name: result.name })
      message.success(`Welcome ${result.name}`)
      navigate('/')
    } catch (e) {
      setError(e.response?.data?.error || 'Invalid email')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div style={{
      minHeight: '100vh',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      background: '#f5f7fa',
      padding: 24,
    }}>
      <Card style={{ width: 400, boxShadow: '0 2px 12px rgba(0,0,0,0.08)' }}>
        <div style={{ textAlign: 'center', marginBottom: 32 }}>
          <ShopOutlined style={{ fontSize: 48, color: '#1677ff', marginBottom: 16 }} />
          <Title level={3} style={{ margin: 0 }}>Seller Dashboard</Title>
          <Text type="secondary">Enter your email to continue</Text>
        </div>

        <Space direction="vertical" style={{ width: '100%' }} size="middle">
          <Input
            size="large"
            placeholder="your@email.com"
            prefix={<MailOutlined />}
            value={email}
            onChange={e => { setEmail(e.target.value); setError('') }}
            onPressEnter={handleSubmit}
          />

          {error && <Alert type="error" message={error} showIcon />}

          <Button
            type="primary"
            size="large"
            block
            loading={loading}
            onClick={handleSubmit}
          >
            Enter Dashboard
          </Button>

          <div style={{ textAlign: 'center' }}>
            <Text type="secondary" style={{ fontSize: 12 }}>
              Use @seller.com for full access or @buyer.com for buyer view
            </Text>
          </div>
        </Space>
      </Card>
    </div>
  )
}
