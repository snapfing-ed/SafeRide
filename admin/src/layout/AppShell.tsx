import { Layout, Menu, Button, Typography, Space, Avatar, theme as antdTheme } from 'antd';
import {
  DashboardOutlined,
  UserSwitchOutlined,
  CarOutlined,
  EnvironmentOutlined,
  BarChartOutlined,
  FileTextOutlined,
  WarningOutlined,
  SettingOutlined,
  QuestionCircleOutlined,
  LogoutOutlined,
  BulbOutlined,
  BulbFilled,
} from '@ant-design/icons';
import { Outlet, useNavigate, useLocation } from 'react-router-dom';
import { useAuthStore } from '../core/auth/authStore';
import { useThemeStore } from '../core/theme/ThemeStore';
import { SAFERIDE_COLORS } from '../core/theme/safeRideTheme';

const { Header, Sider, Content } = Layout;

const PAGE_TITLES: Record<string, string> = {
  '/': 'Dashboard',
  '/riders/pending': 'Rider Verification',
  '/riders': 'Rider Management',
  '/rides/active': 'Ride Monitoring',
  '/analytics': 'Analytics',
  '/reports': 'Reports',
  '/incidents': 'Incident Management',
};

export function AppShell() {
  const navigate = useNavigate();
  const location = useLocation();
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);
  const isDark = useThemeStore((s) => s.isDark);
  const toggleTheme = useThemeStore((s) => s.toggleTheme);
  const { token } = antdTheme.useToken();

  const menuItems = [
    { key: '/', icon: <DashboardOutlined />, label: 'Dashboard' },
    { key: '/riders/pending', icon: <UserSwitchOutlined />, label: 'Rider Verification' },
    { key: '/riders', icon: <CarOutlined />, label: 'Rider Management' },
    { key: '/rides/active', icon: <EnvironmentOutlined />, label: 'Ride Monitoring' },
    { key: '/analytics', icon: <BarChartOutlined />, label: 'Analytics' },
    { key: '/reports', icon: <FileTextOutlined />, label: 'Reports' },
    { key: '/incidents', icon: <WarningOutlined />, label: 'Incident Management' },
  ];

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <Layout className="admin-shell" style={{ minHeight: '100vh' }}>
      <Sider
        className="admin-sider"
        breakpoint="lg"
        collapsedWidth={0}
        width={256}
        theme="dark"
        style={{
          backgroundColor: SAFERIDE_COLORS.siderBg,
          position: 'sticky',
          top: 0,
          height: '100vh',
          overflow: 'hidden',
        }}
      >
        <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
          {/* Brand header */}
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 12,
              padding: '20px 20px',
              borderBottom: '1px solid rgba(255,255,255,0.08)',
              flexShrink: 0,
            }}
          >
            <div
              className="admin-logo-mark"
              style={{
                width: 40, height: 40, borderRadius: 10, backgroundColor: '#ffffff', padding: 4,
                background: 'linear-gradient(180deg, #C8F169 0%, #B7E95B 100%)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                overflow: 'hidden',
                flexShrink: 0,
              }}
            >
              <img
                src="/logo-icon.webp"
                alt="SafeRide logo"
                className="admin-logo-image"
              />
            </div>
            <div>
              <div style={{ color: '#fff', fontWeight: 700, fontSize: 16, lineHeight: 1.2 }}>
                SafeRide Admin
              </div>
              <div style={{ color: 'rgba(255,255,255,0.55)', fontSize: 12 }}>
                Enterprise Control
              </div>
            </div>
          </div>

          {/* Navigation */}
          <div style={{ flex: 1, overflowY: 'auto' }}>
            <Menu
              className="admin-menu"
              theme="dark"
              mode="inline"
              selectedKeys={[location.pathname]}
              items={menuItems}
              onClick={({ key }) => navigate(key)}
              style={{
                borderRight: 'none',
                padding: '12px 10px',
                backgroundColor: SAFERIDE_COLORS.siderBg,
              }}
            />
          </div>

          {/* Bottom actions */}
          <div
            style={{
              padding: 16,
              borderTop: '1px solid rgba(255,255,255,0.08)',
              display: 'flex',
              flexDirection: 'column',
              gap: 8,
              flexShrink: 0,
            }}
          >
            <Button danger type="primary" block icon={<WarningOutlined />}>
              Safety Alert
            </Button>
            <Button
              type="text"
              block
              icon={<SettingOutlined />}
              style={{ color: 'rgba(255,255,255,0.78)', textAlign: 'left' }}
            >
              Settings
            </Button>
            <Button
              type="text"
              block
              icon={<QuestionCircleOutlined />}
              style={{ color: 'rgba(255,255,255,0.78)', textAlign: 'left' }}
            >
              Support
            </Button>
            <Button
              type="text"
              block
              icon={<LogoutOutlined />}
              onClick={handleLogout}
              style={{ color: 'rgba(255,255,255,0.78)', textAlign: 'left' }}
            >
              Logout
            </Button>
          </div>
        </div>
      </Sider>

      <Layout style={{ minWidth: 0 }}>
        <Header
          className="admin-header"
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            padding: '0 32px',
            background: token.colorBgContainer,
            borderBottom: `1px solid ${token.colorBorderSecondary}`,
            height: 64,
            position: 'sticky',
            top: 0,
            zIndex: 10,
          }}
        >
          <Typography.Text className="admin-page-title" strong style={{ fontSize: 16, color: token.colorText }}>
            {PAGE_TITLES[location.pathname] ?? 'SafeRide Admin'}
          </Typography.Text>

          <Space size="middle">
            <Typography.Text style={{ color: token.colorTextSecondary }}>
              {user?.fullName ?? user?.email}
            </Typography.Text>
            <Avatar className="admin-user-avatar" style={{ backgroundColor: SAFERIDE_COLORS.primary, verticalAlign: 'middle' }}>
              {(user?.fullName?.[0] ?? user?.email?.[0] ?? 'U').toUpperCase()}
            </Avatar>
            <Button
              icon={isDark ? <BulbFilled /> : <BulbOutlined />}
              onClick={toggleTheme}
            >
              {isDark ? 'Light' : 'Dark'}
            </Button>
          </Space>
        </Header>

        <Content className="admin-content" style={{ padding: '32px 40px', minWidth: 0 }}>
          <div style={{ maxWidth: 1400, margin: '0 auto' }}>
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  );
}



