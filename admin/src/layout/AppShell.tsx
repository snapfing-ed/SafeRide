import { Layout, Menu, Button, Typography, Space } from 'antd';
import { Outlet, useNavigate, useLocation } from 'react-router-dom';
import { useAuthStore } from '../core/auth/authStore';
import { useThemeStore } from '../core/theme/ThemeStore';

const { Header, Sider, Content } = Layout;

export function AppShell() {
  const navigate = useNavigate();
  const location = useLocation();
  const user = useAuthStore((s) => s.user);
  const isDark = useThemeStore((s) => s.isDark);
  const toggleTheme = useThemeStore((s) => s.toggleTheme);
  const logout = useAuthStore((s) => s.logout);


  const menuItems = [
    { key: '/', label: 'Dashboard' },
    { key: '/riders/pending', label: 'Pending Riders' },
    { key: '/riders', label: 'All Riders' },
    { key: '/rides/active', label: 'Active Rides' },
  ];

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider>
        <div style={{ color: 'white', textAlign: 'center', padding: 16, fontWeight: 600 }}>
          SafeRide Admin
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          items={menuItems}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header style={{ background: '#fff', display: 'flex', justifyContent: 'flex-end', alignItems: 'center', padding: '0 24px' }}>
          <Space>
            <Typography.Text>{user?.fullName ?? user?.email}</Typography.Text>
            <Button onClick={handleLogout}>Log out</Button>
            <Button onClick={toggleTheme}>{isDark ? 'Light Mode' : 'Dark Mode'}</Button>
          </Space>
        </Header>
        <Content style={{ margin: 24 }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}