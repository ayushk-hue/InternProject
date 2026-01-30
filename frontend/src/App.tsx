import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Toaster } from 'sonner';
import { AuthProvider, useAuth } from './hooks/useAuth';
import { ThemeProvider } from './hooks/useTheme';
import { PrivateRoute } from './components/common/PrivateRoute';
import { Layout } from './components/common/Layout';
import { motion } from 'framer-motion';
import { Wallet } from 'lucide-react';

/**
 * Main App Component - Application entry point and routing.
 * 
 * WHY: Uses React.lazy for code splitting - each page loads only when needed,
 * reducing initial bundle size and improving load time.
 * 
 * Routing logic:
 * - "/" redirects to role-specific dashboard if authenticated, else login
 * - Role-based routes protected by PrivateRoute component
 * - Transactions page restricted to USER role only
 */
const LoginPage = React.lazy(() => import('./pages/LoginPage'));
const MakerDashboard = React.lazy(() => import('./pages/MakerDashboard'));
const CheckerDashboard = React.lazy(() => import('./pages/CheckerDashboard'));
const TransactionsPage = React.lazy(() => import('./pages/TransactionsPage'));
const UserDashboard = React.lazy(() => import('./pages/UserDashboard'));

// WHY: Configure React Query with sensible defaults
// refetchOnWindowFocus: false prevents unnecessary refetches when user switches tabs
// retry: 1 allows one retry on failure before showing error
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      retry: 1,
    },
  },
});

// Beautiful Loading Component
const LoadingFallback = () => (
  <div className="min-h-screen flex items-center justify-center bg-gray-50 dark:bg-gray-950">
    <div className="text-center">
      <motion.div
        animate={{
          rotate: 360,
          scale: [1, 1.2, 1],
        }}
        transition={{
          rotate: { duration: 2, repeat: Infinity, ease: "linear" },
          scale: { duration: 1, repeat: Infinity, ease: "easeInOut" }
        }}
        className="inline-block mb-4"
      >
        <div className="relative">
          <div className="absolute inset-0 bg-gradient-to-r from-primary-400 to-accent-400 rounded-2xl blur-xl opacity-50 animate-pulse"></div>
          <div className="relative bg-gradient-to-r from-primary-500 to-accent-500 p-4 rounded-2xl shadow-glow">
            <Wallet className="w-12 h-12 text-white" />
          </div>
        </div>
      </motion.div>
      <motion.div
        initial={{ opacity: 0, y: 10 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.2 }}
      >
        <h2 className="text-2xl font-bold text-gradient mb-2">Loading...</h2>
        <div className="flex gap-1 justify-center">
          {[0, 1, 2].map((i) => (
            <motion.div
              key={i}
              animate={{ y: [0, -10, 0] }}
              transition={{
                duration: 0.6,
                repeat: Infinity,
                delay: i * 0.1,
              }}
              className="w-2 h-2 bg-gradient-to-r from-primary-500 to-accent-500 rounded-full shadow-glow"
            />
          ))}
        </div>
      </motion.div>
    </div>
  </div>
);

/**
 * App Routes Component - Defines all application routes.
 * 
 * WHY: Centralized routing makes it easy to see all routes and their protection.
 * Role-based redirects ensure users land on their appropriate dashboard.
 */
function AppRoutes() {
  const { isAuthenticated, role } = useAuth();

  return (
    <Routes>
      {/* WHY: Root path redirects based on authentication and role
          This provides seamless navigation - users always land on their dashboard */}
      <Route path="/" element={
        isAuthenticated ? (
          role === 'MAKER' ? <Navigate to="/maker" replace /> : 
          role === 'CHECKER' ? <Navigate to="/checker" replace /> : 
          <Navigate to="/user" replace />
        ) : (
          <LoginPage />
        )
      } />

      <Route path="/maker" element={
        <PrivateRoute requiredRole="MAKER">
          <Layout>
            <MakerDashboard />
          </Layout>
        </PrivateRoute>
      } />

      <Route path="/checker" element={
        <PrivateRoute requiredRole="CHECKER">
          <Layout>
            <CheckerDashboard />
          </Layout>
        </PrivateRoute>
      } />

      <Route path="/user" element={
        <PrivateRoute requiredRole="USER">
          <Layout>
            <UserDashboard />
          </Layout>
        </PrivateRoute>
      } />

      <Route path="/transactions" element={
        <PrivateRoute requiredRole="USER">
          <Layout>
            <TransactionsPage />
          </Layout>
        </PrivateRoute>
      } />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ThemeProvider>
        <BrowserRouter>
          <AuthProvider>
            <React.Suspense fallback={<LoadingFallback />}>
              <AppRoutes />
            </React.Suspense>
            <Toaster position="top-right" richColors />
          </AuthProvider>
        </BrowserRouter>
      </ThemeProvider>
    </QueryClientProvider>
  );
}

export default App;
