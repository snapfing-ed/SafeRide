import { Layout, Menu, Button, Typography, Space, Avatar } from 'antd';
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

const { Header, Sider, Content } = Layout;

export function AppShell() {
  const navigate = useNavigate();
  const location = useLocation();
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);
  const isDark = useThemeStore((s) => s.isDark);
  const toggleTheme = useThemeStore((s) => s.toggleTheme);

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
    <Layout style={{ minHeight: '100vh' }}>
      <Sider
        width={260}
        theme="dark"
        style={{
          backgroundColor: '#1E293B',
          position: 'sticky',
          top: 0,
          height: '100vh',
          overflow: 'hidden',
        }}
      >
        {/* Single flex container we fully control - AntD's own internal
            wrapper around Sider's children doesn't reliably inherit flex
            styles applied directly to <Sider>, so we own the layout here. */}
        <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
          {/* Brand header */}
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 12,
              padding: '20px 24px',
              borderBottom: '1px solid rgba(255,255,255,0.08)',
              flexShrink: 0,
            }}
          >
            <img
              src="/logo.png"
              alt="SafeRide logo"
              style={{ width: 40, height: 40, borderRadius: 10 }}
            />
            <div>
              <div style={{ color: '#fff', fontWeight: 700, fontSize: 16, lineHeight: 1.2 }}>
                SafeRide Admin
              </div>
              <div style={{ color: 'rgba(255,255,255,0.5)', fontSize: 12 }}>
                Enterprise Control
              </div>
            </div>
          </div>

          {/* Navigation - grows to fill remaining space, pushing footer down */}
          <div style={{ flex: 1, overflowY: 'auto' }}>
            <Menu
              theme="dark"
              mode="inline"
              selectedKeys={[location.pathname]}
              items={menuItems}
              onClick={({ key }) => navigate(key)}
              style={{
                borderRight: 'none',
                padding: '12px 8px',
                backgroundColor: '#1E293B',
              }}
            />
          </div>

          {/* Bottom actions - pinned at the very bottom of the sidebar */}
          <div
            style={{
              padding: '16px',
              borderTop: '1px solid rgba(255,255,255,0.08)',
              display: 'flex',
              flexDirection: 'column',
              gap: 8,
              flexShrink: 0,
            }}
          >
            <Button danger block icon={<WarningOutlined />} style={{ borderRadius: 8 }}>
              Safety Alert
            </Button>
            <Button
              type="text"
              block
              icon={<SettingOutlined />}
              style={{ color: 'rgba(255,255,255,0.75)', textAlign: 'left' }}
            >
              Settings
            </Button>
            <Button
              type="text"
              block
              icon={<QuestionCircleOutlined />}
              style={{ color: 'rgba(255,255,255,0.75)', textAlign: 'left' }}
            >
              Support
            </Button>
            <Button
              type="text"
              block
              icon={<LogoutOutlined />}
              onClick={handleLogout}
              style={{ color: 'rgba(255,255,255,0.75)', textAlign: 'left' }}
            >
              Logout
            </Button>
          </div>
        </div>
      </Sider>

      <Layout>
        <Header
          style={{
            display: 'flex',
            justifyContent: 'flex-end',
            alignItems: 'center',
            padding: '0 32px',
            background: '#ffffff',
            borderBottom: '1px solid #e0e3e5',
            height: 64,
          }}
        >
          <Space size="middle">
            <Typography.Text style={{ color: '#3f4941' }}>
              {user?.fullName ?? user?.email}
            </Typography.Text>
            <Avatar style={{ backgroundColor: '#0D7C4B', verticalAlign: 'middle' }}>
              {(user?.fullName?.[0] ?? user?.email?.[0] ?? 'U').toUpperCase()}
            </Avatar>
            <Button
              icon={isDark ? <BulbFilled /> : <BulbOutlined />}
              onClick={toggleTheme}
              style={{ borderRadius: 8 }}
            >
              {isDark ? 'Light Mode' : 'Dark Mode'}
            </Button>
          </Space>
        </Header>
        <Content style={{ margin: 32, maxWidth: 1440, width: '100%', alignSelf: 'center' }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}

