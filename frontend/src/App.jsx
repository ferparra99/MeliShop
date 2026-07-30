import { useEffect, useState, useCallback } from 'react'
import { Layout, Menu, Typography, Space, Avatar, App as AntApp, ConfigProvider, Button } from 'antd'
import { ShoppingOutlined, FireOutlined, PlusOutlined, ShopOutlined, LogoutOutlined } from '@ant-design/icons'
import { BrowserRouter, Routes, Route, useNavigate, useLocation } from 'react-router-dom'
import { OrdersPage } from './pages/OrdersPage'
import { OrderDetailPage } from './pages/OrderDetailPage'
import { PriorityQueuePage } from './pages/PriorityQueuePage'
import { CreateOrderPage } from './pages/CreateOrderPage'
import { LoginPage } from './pages/LoginPage'
import './styles/global.css'

const { Header, Content, Sider } = Layout
const { Text } = Typography

function AppLayout() {
  const navigate = useNavigate()
  const location = useLocation()
  const [user, setUser] = useState(null)
  const [loadingUser, setLoadingUser] = useState(true)

  useEffect(() => {
    const stored = localStorage.getItem('dashboard_user')
    if (stored) {
      try { setUser(JSON.parse(stored)) } catch {}
    }
    setLoadingUser(false)
  }, [])

  const handleLogin = useCallback((data) => {
    localStorage.setItem('dashboard_user', JSON.stringify(data))
    localStorage.setItem('dashboard_email', data.email)
    setUser(data)
  }, [])

  const handleLogout = useCallback(() => {
    localStorage.removeItem('dashboard_user')
    localStorage.removeItem('dashboard_email')
    setUser(null)
    navigate('/login')
  }, [navigate])

  if (loadingUser) return null

  if (!user) {
    return (
      <Routes>
        <Route path="*" element={<LoginPage onLogin={handleLogin} />} />
      </Routes>
    )
  }

  const isSeller = user.role === 'SELLER'
  const isBuyer = user.role === 'BUYER'
  const selectedKey = location.pathname.startsWith('/priority') ? 'priority'
    : location.pathname.startsWith('/create-order') ? 'create-order' : 'orders'

  const menuItems = [
    {
      key: 'orders',
      icon: <ShoppingOutlined />,
      label: 'Orders',
      onClick: () => navigate('/'),
    },
    ...(isSeller ? [{
      key: 'priority',
      icon: <FireOutlined />,
      label: 'Priority Queue',
      onClick: () => navigate('/priority'),
    }] : []),
    {
      key: 'create-order',
      icon: <PlusOutlined />,
      label: 'New Order',
      onClick: () => navigate('/create-order'),
    },
  ]

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider width={220} theme="dark" breakpoint="lg" collapsedWidth={0}>
        <div style={{ padding: '20px 16px 16px', borderBottom: '1px solid #2d2d2d' }}>
          <Space>
            <Avatar icon={<ShopOutlined />} style={{ background: '#1677ff' }} />
            <div>
              <div style={{ color: '#fff', fontWeight: 600, fontSize: 14, lineHeight: 1.2 }}>
                {user.name ?? 'User'}
              </div>
              <Text style={{ color: '#999', fontSize: 11 }}>{user.email}</Text>
            </div>
          </Space>
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[selectedKey]}
          style={{ marginTop: 8, borderRight: 0 }}
          items={menuItems}
        />
        <div style={{ padding: '16px', borderTop: '1px solid #2d2d2d', marginTop: 16 }}>
          <Button
            type="text"
            icon={<LogoutOutlined />}
            onClick={handleLogout}
            style={{ color: '#999', width: '100%', textAlign: 'left' }}
          >
            Logout
          </Button>
        </div>
      </Sider>

      <Layout>
        <Header style={{
          background: '#fff',
          padding: '0 24px',
          borderBottom: '1px solid #f0f0f0',
          display: 'flex',
          alignItems: 'center',
        }}>
          <Typography.Title level={4} style={{ margin: 0, color: '#1677ff' }}>
            Seller Dashboard
          </Typography.Title>
        </Header>

        <Content style={{ background: '#f5f7fa' }}>
          <Routes>
            <Route
              path="/"
              element={<OrdersPage sellerId={1} email={user.email} role={user.role} />}
            />
            <Route path="/orders/:id" element={<OrderDetailPage role={user.role} />} />
            {isSeller && (
              <Route
                path="/priority"
                element={<PriorityQueuePage sellerId={1} />}
              />
            )}
            <Route
              path="/create-order"
              element={<CreateOrderPage sellerId={1} email={user.email} role={user.role} />}
            />
            <Route path="/login" element={<LoginPage onLogin={handleLogin} />} />
          </Routes>
        </Content>
      </Layout>
    </Layout>
  )
}

export default function App() {
  return (
    <ConfigProvider theme={{ token: { colorPrimary: '#1677ff', borderRadius: 8 } }}>
      <AntApp>
        <BrowserRouter>
          <AppLayout />
        </BrowserRouter>
      </AntApp>
    </ConfigProvider>
  )
}
