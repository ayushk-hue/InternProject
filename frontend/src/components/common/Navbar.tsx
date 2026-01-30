import React from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { useTheme } from '../../hooks/useTheme';
import { LogOut, User, Wallet, Moon, Sun } from 'lucide-react';
import { motion } from 'framer-motion';

export const Navbar: React.FC = () => {
  const { username, role, logout } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  const getDashboardLink = () => {
    if (role === 'MAKER') return '/maker';
    if (role === 'CHECKER') return '/checker';
    if (role === 'USER') return '/user';
    return '/';
  };

  const isActive = (path: string) => location.pathname === path;

  return (
    <motion.nav
      initial={{ y: -100 }}
      animate={{ y: 0 }}
      transition={{ duration: 0.5, ease: "easeOut" }}
      className="bg-white/95 dark:bg-gray-900/95 backdrop-blur-xl shadow-lg border-b-2 border-gray-200 dark:border-gray-800 sticky top-0 z-50 text-gray-900 dark:text-white"
    >
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex justify-between h-16">
          <div className="flex items-center">
            <Link to={getDashboardLink()} className="flex items-center gap-3 group">
              <motion.div
                whileHover={{ rotate: 360, scale: 1.1 }}
                transition={{ duration: 0.5 }}
                className="bg-gradient-to-br from-primary-500 to-emerald-500 p-2.5 rounded-xl shadow-lg"
              >
                <Wallet className="w-6 h-6 text-white" />
              </motion.div>
              <span className="text-2xl font-bold bg-gradient-to-r from-primary-600 via-emerald-600 to-accent-600 bg-clip-text text-transparent">
                ParsePay
              </span>
            </Link>
            <div className="ml-10 flex space-x-2">
              {role === 'MAKER' && (
                <NavLink to="/maker" label="Dashboard" isActive={isActive('/maker')} />
              )}
              {role === 'CHECKER' && (
                <NavLink to="/checker" label="Approval Queue" isActive={isActive('/checker')} />
              )}
              {role === 'USER' && (
                <>
                  <NavLink to="/user" label="Dashboard" isActive={isActive('/user')} />
                  <NavLink to="/transactions" label="Transactions" isActive={isActive('/transactions')} />
                </>
              )}
            </div>
          </div>
          <div className="flex items-center space-x-3">
            {/* Dark Mode Toggle */}
            <motion.button
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
              onClick={toggleTheme}
              className="relative p-2.5 rounded-xl bg-gray-100 dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 hover:border-primary-400 dark:hover:border-primary-500 overflow-hidden group transition-colors"
              aria-label="Toggle theme"
            >
              <motion.div
                initial={false}
                animate={{
                  rotate: isDark ? 180 : 0,
                  scale: isDark ? 0 : 1,
                }}
                transition={{ duration: 0.3 }}
                className="absolute inset-0 flex items-center justify-center"
              >
                <Sun className="w-5 h-5 text-amber-500" />
              </motion.div>
              <motion.div
                initial={false}
                animate={{
                  rotate: isDark ? 0 : -180,
                  scale: isDark ? 1 : 0,
                }}
                transition={{ duration: 0.3 }}
                className="flex items-center justify-center"
              >
                <Moon className="w-5 h-5 text-blue-400" />
              </motion.div>
            </motion.button>

            <motion.div
              initial={{ opacity: 0, x: 20 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ delay: 0.2 }}
              className="flex items-center gap-3 px-4 py-2.5 rounded-xl bg-gray-100 dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700"
            >
              <div className="bg-gradient-to-br from-primary-500 to-emerald-500 p-2 rounded-lg shadow-lg">
                <User className="w-4 h-4 text-white" />
              </div>
              <span className="text-sm font-bold text-gray-900 dark:text-white">{username}</span>
              <span className="px-3 py-1 text-xs font-bold rounded-full bg-gradient-to-r from-primary-500 to-emerald-500 text-white shadow-lg">
                {role}
              </span>
            </motion.div>
            <motion.button
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
              onClick={handleLogout}
              className="flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-bold text-gray-700 dark:text-gray-200 hover:bg-red-50 dark:hover:bg-red-900/30 hover:text-red-600 dark:hover:text-red-400 transition-all duration-300 border-2 border-gray-300 dark:border-gray-700 hover:border-red-300 dark:hover:border-red-700"
            >
              <LogOut className="w-4 h-4" />
              <span>Logout</span>
            </motion.button>
          </div>
        </div>
      </div>
    </motion.nav>
  );
};

interface NavLinkProps {
  to: string;
  label: string;
  isActive: boolean;
}

const NavLink: React.FC<NavLinkProps> = ({ to, label, isActive }) => (
  <Link to={to}>
    <motion.div
      whileHover={{ y: -2, scale: 1.02 }}
      className={`px-5 py-2.5 rounded-xl text-sm font-bold transition-all duration-300 ${
        isActive
          ? 'bg-gradient-to-r from-primary-500 to-emerald-500 text-white shadow-lg'
          : 'text-gray-700 dark:text-gray-300 hover:bg-gray-100 dark:hover:bg-gray-800 hover:text-primary-600 dark:hover:text-primary-400'
      }`}
    >
      {label}
    </motion.div>
  </Link>
);
