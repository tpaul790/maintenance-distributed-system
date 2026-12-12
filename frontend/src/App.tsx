import { Navigate, Route, Routes } from 'react-router-dom';
import Required from './components/Required';
import SessionStatus from './components/SessionStatus';
import { getSession } from './lib/auth';
import AccountPage from './pages/AccountPage';
import LoginPage from './pages/LoginPage';
import UtilityBillingPage from './pages/UtilityBillingPage';
import AdminOverview from './pages/admin/AdminOverview';
import Overview from './pages/admin/Overview';
import Entrances from './pages/admin/Entrances';
import Apartments from './pages/admin/Apartments';
import ApartmentDetails from './pages/admin/ApartmentDetails';
import Utilities from './pages/admin/Utilities';
import Enrollment from './pages/admin/Enrollment';

function Home() {
  return getSession()?.role === 'ADMIN' ? (
    <Navigate to="/manage" replace />
  ) : (
    <Navigate to="/utilities" replace />
  );
}

function UtilitiesRoute() {
  return getSession()?.role === 'ADMIN' ? (
    <Navigate to="/manage/utilities" replace />
  ) : (
    <UtilityBillingPage />
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Required auth={false}><LoginPage /></Required>} />
      <Route path="/" element={<Required auth><Home /></Required>} />
      <Route path="/account" element={<Required auth><AccountPage /></Required>} />
      <Route path="/utilities" element={<Required auth><UtilitiesRoute /></Required>} />
      <Route path="/manage" element={<Required auth role="admin"><AdminOverview /></Required>}>
        <Route index element={<Overview />} />
        <Route path="entrances" element={<Entrances />} />
        <Route path="apartments" element={<Apartments />} />
        <Route path="apartments/:id" element={<ApartmentDetails />} />
        <Route path="enrollment" element={<Enrollment />} />
        <Route path="utilities" element={<Utilities />} />
        <Route path="session" element={<SessionStatus />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
