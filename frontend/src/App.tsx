import { Navigate, Route, Routes } from 'react-router-dom';
import LoginPage from './pages/LoginPage';
import StatusPage from './pages/StatusPage';
import TenantManagementPage from './pages/TenantManagementPage';
import UtilityBillingPage from './pages/UtilityBillingPage';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/" element={<StatusPage />} />
      <Route path="/tenants" element={<TenantManagementPage />} />
      <Route path="/utilities" element={<UtilityBillingPage />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
