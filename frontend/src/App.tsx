import { Navigate, Route, Routes } from 'react-router-dom';
import Required from './components/Required';
import SessionStatus from './components/SessionStatus';
import { getSession } from './lib/auth';
import LoginPage from './pages/LoginPage';
import StatusPage from './pages/StatusPage';
<<<<<<< HEAD
import UtilityBillingPage from './pages/UtilityBillingPage';
=======
import AdminOverview from './pages/admin/AdminOverview';
import Overview from './pages/admin/Overview';
import Entrances from './pages/admin/Entrances';
import EntranceApartments from './pages/admin/EntranceApartments';

function Home() {
  return getSession()?.role === 'ADMIN' ? <Navigate to="/manage" replace /> : <StatusPage />;
}
>>>>>>> f58a35f (add admin frontend base UI)

export default function App() {
  return (
    <Routes>
<<<<<<< HEAD
      <Route path="/login" element={<LoginPage />} />
      <Route path="/" element={<StatusPage />} />
      <Route path="/utilities" element={<UtilityBillingPage />} />
=======
      <Route path="/login" element={<Required auth={false}><LoginPage /></Required>} />
      <Route path="/" element={<Required auth><Home /></Required>} />
      <Route path="/manage" element={<Required auth role="admin"><AdminOverview /></Required>}>
        <Route index element={<Overview />} />
        <Route path="entrances" element={<Entrances />} />
        <Route path="entrances/:entranceId" element={<EntranceApartments />} />
        <Route path="session" element={<SessionStatus />} />
      </Route>
>>>>>>> f58a35f (add admin frontend base UI)
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
