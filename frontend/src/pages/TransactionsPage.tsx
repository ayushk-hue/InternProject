import React, { useState, useMemo } from 'react';
import { useQuery } from '@tanstack/react-query';
import { transactionService } from '../services/transactionService';
import { userService } from '../services/userService';
import { TrendingUp, TrendingDown, Wallet, Hash, ArrowUpRight, ArrowDownRight, Calendar, AlertCircle, RefreshCw, Filter, ShoppingBag, Coffee, Car, Home, Smartphone, CreditCard, DollarSign, PieChart, ChevronLeft, ChevronRight } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';

const TransactionsPage: React.FC = () => {
  const navigate = useNavigate();
  const userRole = localStorage.getItem('role');
  const isUser = userRole === 'USER' || userRole === 'user';
  
  // Filters state - default 'all' so user sees all transactions (not just last 30 days)
  const [dateFilter, setDateFilter] = useState<'all' | '7days' | '30days' | 'custom'>('all');
  const [categoryFilter, setCategoryFilter] = useState<string>('all');
  const [typeFilter, setTypeFilter] = useState<string>('all');
  const [customDateFrom, setCustomDateFrom] = useState('');
  const [customDateTo, setCustomDateTo] = useState('');
  
  // Pagination state
  const [currentPage, setCurrentPage] = useState(0);
  const [pageSize] = useState(10);
  
  // Calculate date range
  const getDateRange = () => {
    const today = new Date();
    let dateFrom: string | undefined;
    let dateTo: string | undefined;
    
    if (dateFilter === '7days') {
      const date = new Date(today);
      date.setDate(date.getDate() - 7);
      dateFrom = date.toISOString().split('T')[0];
    } else if (dateFilter === '30days') {
      const date = new Date(today);
      date.setDate(date.getDate() - 30);
      dateFrom = date.toISOString().split('T')[0];
    } else if (dateFilter === 'custom' && customDateFrom) {
      dateFrom = customDateFrom;
      dateTo = customDateTo || undefined;
    }
    
    return { dateFrom, dateTo };
  };
  
  const { dateFrom, dateTo } = getDateRange();
  
  const { data: summary, isLoading: isSummaryLoading, isError: isSummaryError, error: summaryError, refetch: refetchSummary } = useQuery({
    queryKey: ['financial-summary', isUser],
    queryFn: async () => {
      if (isUser) {
        return userService.getUserSummary();
      }
      return transactionService.getSummary();
    },
    retry: 1,
    staleTime: 30000,
  });

  const { data: transactionsPage, isLoading: isTransactionsLoading, isError: isTransactionsError, error: transactionsError, refetch: refetchTransactions } = useQuery({
    queryKey: ['user-transactions', isUser, dateFrom, dateTo, categoryFilter, typeFilter, currentPage, pageSize],
    queryFn: async () => {
      if (isUser) {
        return userService.getUserTransactions(
          currentPage,
          pageSize,
          typeFilter !== 'all' ? typeFilter : undefined,
          categoryFilter !== 'all' ? categoryFilter : undefined
        );
      }
      return transactionService.getTransactions({ 
        dateFrom,
        dateTo,
        category: categoryFilter !== 'all' ? categoryFilter : undefined,
        transactionType: typeFilter !== 'all' ? typeFilter : undefined,
        page: currentPage, 
        size: pageSize 
      });
    },
    retry: 1,
    staleTime: 10000,
  });

  // Safe number conversion
  const safeNumber = (val: any): number => {
    if (val === null || val === undefined) return 0;
    const num = Number(val);
    return isNaN(num) ? 0 : num;
  };
  
  // Format currency
  const formatCurrency = (amount: number): string => {
    return `₹${amount.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  };
  
  // Check if there's any data
  const hasAnyData = summary && (
    safeNumber(summary.totalCredits) > 0 ||
    safeNumber(summary.totalDebits) > 0 ||
    safeNumber(summary.transactionCount) > 0
  );
  
  // Calculate insights
  const insights = useMemo(() => {
    const credits = safeNumber(summary?.totalCredits);
    const debits = safeNumber(summary?.totalDebits);
    const balance = safeNumber(summary?.currentBalance);
    const count = safeNumber(summary?.transactionCount);
    
    const savingsRate = credits > 0 ? ((credits - debits) / credits) * 100 : 0;
    const avgTransaction = count > 0 ? debits / count : 0;
    
    return {
      savingsRate: savingsRate.toFixed(1),
      avgTransaction,
      netChange: credits - debits,
      spendingPercentage: credits > 0 ? (debits / credits) * 100 : 0
    };
  }, [summary]);
  
  // Get category icon
  const getCategoryIcon = (category: string) => {
    const cat = category?.toUpperCase() || '';
    if (cat.includes('SHOP') || cat.includes('RETAIL')) return ShoppingBag;
    if (cat.includes('FOOD') || cat.includes('RESTAURANT')) return Coffee;
    if (cat.includes('TRANSPORT') || cat.includes('FUEL') || cat.includes('TRAVEL')) return Car;
    if (cat.includes('BILL') || cat.includes('UTILITY')) return Home;
    if (cat.includes('MOBILE') || cat.includes('RECHARGE')) return Smartphone;
    if (cat.includes('TRANSFER') || cat.includes('PAYMENT')) return CreditCard;
    return DollarSign;
  };
  
  // Get sorted categories
  const sortedCategories = useMemo(() => {
    if (!summary?.categoryBreakdown) return [];
    return Object.entries(summary.categoryBreakdown)
      .map(([category, amount]) => ({ category, amount: safeNumber(amount) }))
      .sort((a, b) => b.amount - a.amount);
  }, [summary]);
  
  const totalCategoryAmount = sortedCategories.reduce((sum, cat) => sum + cat.amount, 0);

  // Summary cards configuration
  const summaryCards = [
    {
      title: 'Total Income',
      value: safeNumber(summary?.totalCredits),
      icon: TrendingUp,
      color: 'green',
      gradient: 'from-green-500 to-emerald-500',
      bgGradient: 'from-green-50 to-emerald-50',
      borderColor: 'border-green-200'
    },
    {
      title: 'Total Expenses',
      value: safeNumber(summary?.totalDebits),
      icon: TrendingDown,
      color: 'red',
      gradient: 'from-red-500 to-rose-500',
      bgGradient: 'from-red-50 to-rose-50',
      borderColor: 'border-red-200'
    },
    {
      title: 'Current Balance',
      value: safeNumber(summary?.currentBalance),
      icon: Wallet,
      color: 'primary',
      gradient: 'from-primary-500 to-accent-500',
      bgGradient: 'from-primary-50 to-accent-50',
      borderColor: 'border-primary-200'
    },
    {
      title: 'Transactions',
      value: safeNumber(summary?.transactionCount),
      icon: Hash,
      color: 'gray',
      gradient: 'from-gray-600 to-gray-800',
      bgGradient: 'from-gray-50 to-gray-100',
      borderColor: 'border-gray-200',
      isCount: true
    }
  ];

  // Show loading state
  if (isSummaryLoading || isTransactionsLoading) {
    return (
      <div className="flex items-center justify-center min-h-[400px]">
        <div className="text-center">
          <motion.div
            animate={{ rotate: 360 }}
            transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
            className="inline-block mb-4"
          >
            <Wallet className="w-12 h-12 text-primary-600" />
          </motion.div>
          <p className="text-gray-600 dark:text-gray-300 font-semibold">Loading your financial data...</p>
        </div>
      </div>
    );
  }

  // Show error state
  if (isSummaryError || isTransactionsError) {
    return (
      <div className="flex items-center justify-center min-h-[400px]">
        <div className="text-center glass-effect p-8 rounded-2xl max-w-2xl">
          <div className="inline-block p-4 bg-red-100 rounded-full mb-4">
            <AlertCircle className="w-12 h-12 text-red-600" />
          </div>
          <h2 className="text-xl font-bold text-gray-800 mb-2">Unable to Load Data</h2>
          <p className="text-gray-600 mb-4">Please check:</p>
          <div className="text-left bg-gray-50 p-4 rounded-lg space-y-2 mb-4">
            <p className="text-sm text-gray-700">1. Backend server is running</p>
            <p className="text-sm text-gray-700">2. You are logged in</p>
            <p className="text-sm text-gray-700">3. Check browser console (F12) for details</p>
          </div>
          <div className="flex gap-3 justify-center">
            <button
              onClick={() => {
                refetchSummary();
                refetchTransactions();
              }}
              className="flex items-center gap-2 bg-blue-600 text-white px-6 py-2 rounded-lg font-semibold hover:bg-blue-700 transition-all"
            >
              <RefreshCw className="w-4 h-4" />
              Retry
            </button>
            <button
              onClick={() => navigate('/login')}
              className="flex items-center gap-2 bg-gray-600 text-white px-6 py-2 rounded-lg font-semibold hover:bg-gray-700 transition-all"
            >
              Re-login
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6 pb-8">
      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: -20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5 }}
      >
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-bold text-gradient">Financial Manager</h1>
            <p className="text-gray-600 dark:text-gray-300 mt-2 font-medium">Track your income, expenses, and manage your finances</p>
          </div>
          <button
            onClick={() => {
              refetchSummary();
              refetchTransactions();
            }}
            className="flex items-center gap-2 px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl hover:border-primary-500 hover:shadow-md transition-all"
          >
            <RefreshCw className="w-4 h-4 text-gray-600 dark:text-gray-300" />
            <span className="text-sm font-semibold text-gray-700 dark:text-gray-300">Refresh</span>
          </button>
        </div>
      </motion.div>

      {/* No Data State */}
      {!hasAnyData && (
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5 }}
          className="glass-effect rounded-2xl shadow-xl p-12 border border-white/20 text-center"
        >
          <div className="inline-block p-6 bg-gradient-to-r from-primary-100 to-accent-100 dark:from-primary-900/30 dark:to-accent-900/30 rounded-full mb-6">
            <Wallet className="w-16 h-16 text-primary-600 dark:text-primary-400" />
          </div>
          <h2 className="text-2xl font-bold text-gray-800 dark:text-white mb-3">Start Your Financial Journey</h2>
          <p className="text-gray-600 dark:text-gray-300 mb-6 max-w-md mx-auto">
            Begin tracking your finances by parsing SMS messages or getting transactions approved.
          </p>
          <div className="flex flex-wrap gap-4 justify-center">
            {userRole === 'MAKER' && (
              <button
                onClick={() => navigate('/maker')}
                className="flex items-center gap-2 bg-gradient-to-r from-primary-600 to-accent-600 text-white px-6 py-3 rounded-xl font-semibold hover:shadow-lg transition-all"
              >
                <TrendingUp className="w-5 h-5" />
                Parse SMS
              </button>
            )}
            {userRole === 'CHECKER' && (
              <button
                onClick={() => navigate('/checker')}
                className="flex items-center gap-2 bg-gradient-to-r from-primary-600 to-accent-600 text-white px-6 py-3 rounded-xl font-semibold hover:shadow-lg transition-all"
              >
                <TrendingUp className="w-5 h-5" />
                Review Transactions
              </button>
            )}
            {userRole === 'USER' && (
              <button
                onClick={() => navigate('/user')}
                className="flex items-center gap-2 bg-gradient-to-r from-primary-600 to-accent-600 text-white px-6 py-3 rounded-xl font-semibold hover:shadow-lg transition-all"
              >
                <TrendingUp className="w-5 h-5" />
                Parse SMS
              </button>
            )}
          </div>
        </motion.div>
      )}

      {/* Main Content */}
      {hasAnyData && (
        <>
          {/* Summary Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            {summaryCards.map((card, index) => (
              <motion.div
                key={card.title}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ duration: 0.5, delay: index * 0.1 }}
                whileHover={{ scale: 1.02, y: -5 }}
                className={`glass-effect rounded-2xl shadow-xl p-6 border-2 ${card.borderColor} hover:shadow-2xl transition-all duration-300 bg-gradient-to-br ${card.bgGradient}`}
              >
                <div className="flex items-center justify-between mb-3">
                  <p className="text-sm font-semibold text-gray-600 dark:text-gray-400">{card.title}</p>
                  <div className={`bg-gradient-to-r ${card.gradient} p-2.5 rounded-xl shadow-md`}>
                    <card.icon className="w-5 h-5 text-white" />
                  </div>
                </div>
                <p className={`text-3xl font-bold ${
                  card.color === 'green' ? 'text-green-600 dark:text-green-400' :
                  card.color === 'red' ? 'text-red-600 dark:text-red-400' :
                  card.color === 'primary' ? 'text-gradient' :
                  'text-gray-900 dark:text-white'
                }`}>
                  {card.isCount ? card.value : formatCurrency(card.value)}
                </p>
              </motion.div>
            ))}
          </div>

          {/* Insights Cards */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <motion.div
              initial={{ opacity: 0, x: -20 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ delay: 0.4 }}
              className="glass-effect rounded-xl p-4 border-2 border-blue-200 bg-gradient-to-br from-blue-50 to-indigo-50"
            >
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-gray-600 dark:text-gray-400 mb-1">Savings Rate</p>
                  <p className="text-2xl font-bold text-blue-600 dark:text-blue-400">{insights.savingsRate}%</p>
                </div>
                <PieChart className="w-10 h-10 text-blue-500 dark:text-blue-400 opacity-70" />
              </div>
            </motion.div>

            <motion.div
              initial={{ opacity: 0, x: -20 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ delay: 0.5 }}
              className="glass-effect rounded-xl p-4 border-2 border-purple-200 dark:border-purple-700/50 bg-gradient-to-br from-purple-50 to-pink-50 dark:from-purple-900/20 dark:to-pink-900/20"
            >
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-gray-600 dark:text-gray-400 mb-1">Avg Transaction</p>
                  <p className="text-2xl font-bold text-purple-600 dark:text-purple-400">{formatCurrency(insights.avgTransaction)}</p>
                </div>
                <DollarSign className="w-10 h-10 text-purple-500 dark:text-purple-400 opacity-70" />
              </div>
            </motion.div>

            <motion.div
              initial={{ opacity: 0, x: -20 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ delay: 0.6 }}
              className={`glass-effect rounded-xl p-4 border-2 ${insights.netChange >= 0 ? 'border-green-200 dark:border-green-700/50 bg-gradient-to-br from-green-50 to-emerald-50 dark:from-green-900/20 dark:to-emerald-900/20' : 'border-red-200 dark:border-red-700/50 bg-gradient-to-br from-red-50 to-rose-50 dark:from-red-900/20 dark:to-rose-900/20'}`}
            >
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-gray-600 dark:text-gray-400 mb-1">Net Change</p>
                  <p className={`text-2xl font-bold ${insights.netChange >= 0 ? 'text-green-600 dark:text-green-400' : 'text-red-600 dark:text-red-400'}`}>
                    {formatCurrency(Math.abs(insights.netChange))}
                  </p>
                </div>
                {insights.netChange >= 0 ? (
                  <TrendingUp className="w-10 h-10 text-green-500 opacity-70" />
                ) : (
                  <TrendingDown className="w-10 h-10 text-red-500 opacity-70" />
                )}
              </div>
            </motion.div>
          </div>

          {/* Category Breakdown */}
          {sortedCategories.length > 0 && (
            <motion.div
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.5, delay: 0.7 }}
              className="glass-effect rounded-2xl shadow-xl p-6 border border-white/20"
            >
              <div className="flex items-center gap-2 mb-6">
                <div className="bg-gradient-to-r from-primary-500 to-accent-500 p-2 rounded-lg">
                  <PieChart className="w-5 h-5 text-white" />
                </div>
                <h2 className="text-xl font-bold text-gray-800 dark:text-white">Spending by Category</h2>
              </div>
              
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {sortedCategories.map((item, index) => {
                  const Icon = getCategoryIcon(item.category);
                  const percentage = totalCategoryAmount > 0 ? (item.amount / totalCategoryAmount) * 100 : 0;
                  
                  return (
                    <motion.div
                      key={item.category}
                      initial={{ opacity: 0, x: -20 }}
                      animate={{ opacity: 1, x: 0 }}
                      transition={{ delay: 0.8 + index * 0.05 }}
                      className="bg-white dark:bg-gray-800 rounded-xl p-4 border-2 border-gray-200 dark:border-gray-700 hover:border-primary-300 dark:hover:border-primary-600 hover:shadow-md transition-all"
                    >
                      <div className="flex items-center gap-3 mb-2">
                        <div className="bg-gradient-to-r from-primary-100 to-accent-100 dark:from-primary-900/30 dark:to-accent-900/30 p-2 rounded-lg">
                          <Icon className="w-5 h-5 text-primary-600 dark:text-primary-400" />
                        </div>
                        <div className="flex-1">
                          <p className="text-sm font-semibold text-gray-800 dark:text-gray-200">
                            {item.category.replace(/_/g, ' ')}
                          </p>
                          <p className="text-xs text-gray-500 dark:text-gray-400">{percentage.toFixed(1)}% of total</p>
                        </div>
                        <p className="font-bold text-primary-600 dark:text-primary-400">{formatCurrency(item.amount)}</p>
                      </div>
                      <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2">
                        <motion.div
                          initial={{ width: 0 }}
                          animate={{ width: `${percentage}%` }}
                          transition={{ delay: 0.9 + index * 0.05, duration: 0.5 }}
                          className="bg-gradient-to-r from-primary-500 to-accent-500 h-2 rounded-full"
                        />
                      </div>
                    </motion.div>
                  );
                })}
              </div>
            </motion.div>
          )}

          {/* Filters */}
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.9 }}
            className="glass-effect rounded-2xl shadow-xl p-6 border border-white/20"
          >
            <div className="flex items-center gap-2 mb-4">
              <Filter className="w-5 h-5 text-primary-600 dark:text-primary-400" />
              <h2 className="text-lg font-bold text-gray-800 dark:text-white">Filter Transactions</h2>
            </div>
            
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {/* Date Filter */}
              <div>
                <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">Time Period</label>
                <select
                  value={dateFilter}
                  onChange={(e) => setDateFilter(e.target.value as any)}
                  className="w-full px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none text-gray-900 dark:text-white"
                >
                  <option value="all">All Time</option>
                  <option value="7days">Last 7 Days</option>
                  <option value="30days">Last 30 Days</option>
                  <option value="custom">Custom Range</option>
                </select>
              </div>

              {/* Category Filter */}
              <div>
                <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">Category</label>
                <select
                  value={categoryFilter}
                  onChange={(e) => setCategoryFilter(e.target.value)}
                  className="w-full px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none text-gray-900 dark:text-white"
                >
                  <option value="all">All Categories</option>
                  {sortedCategories.map(cat => (
                    <option key={cat.category} value={cat.category}>
                      {cat.category.replace(/_/g, ' ')}
                    </option>
                  ))}
                </select>
              </div>

              {/* Type Filter */}
              <div>
                <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">Type</label>
                <select
                  value={typeFilter}
                  onChange={(e) => setTypeFilter(e.target.value)}
                  className="w-full px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none text-gray-900 dark:text-white"
                >
                  <option value="all">All Types</option>
                  <option value="CREDIT">Income</option>
                  <option value="DEBIT">Expense</option>
                  <option value="BILL">Bills</option>
                </select>
              </div>
            </div>

            {/* Custom Date Range */}
            {dateFilter === 'custom' && (
              <motion.div
                initial={{ opacity: 0, height: 0 }}
                animate={{ opacity: 1, height: 'auto' }}
                exit={{ opacity: 0, height: 0 }}
                className="grid grid-cols-1 md:grid-cols-2 gap-4 mt-4"
              >
                <div>
                  <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">From Date</label>
                  <input
                    type="date"
                    value={customDateFrom}
                    onChange={(e) => setCustomDateFrom(e.target.value)}
                    className="w-full px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none text-gray-900 dark:text-white"
                  />
                </div>
                <div>
                  <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">To Date</label>
                  <input
                    type="date"
                    value={customDateTo}
                    onChange={(e) => setCustomDateTo(e.target.value)}
                    className="w-full px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none text-gray-900 dark:text-white"
                  />
                </div>
              </motion.div>
            )}
          </motion.div>

          {/* Transactions List */}
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 1.0 }}
            className="glass-effect rounded-2xl shadow-xl p-6 border border-white/20"
          >
              <div className="flex items-center justify-between mb-6">
              <div className="flex items-center gap-2">
                <div className="bg-gradient-to-r from-primary-500 to-accent-500 p-2 rounded-lg">
                  <Calendar className="w-5 h-5 text-white" />
                </div>
                <div>
                  <h2 className="text-xl font-bold text-gray-800 dark:text-white">Transaction History</h2>
                  <p className="text-xs text-gray-500 dark:text-gray-400 mt-0.5">
                    Showing {transactionsPage?.content?.length || 0} of {transactionsPage?.totalElements || 0} transactions
                  </p>
                </div>
              </div>
            </div>
            
            <div className="space-y-3">
              {!transactionsPage?.content || transactionsPage?.content?.length === 0 ? (
                <div className="text-center py-12">
                  <div className="inline-block p-4 bg-gradient-to-r from-gray-100 to-gray-200 dark:from-gray-800 dark:to-gray-700 rounded-full mb-4">
                    <Calendar className="w-12 h-12 text-gray-400" />
                  </div>
                  <p className="text-gray-500 dark:text-gray-400 font-semibold">No transactions found</p>
                  <p className="text-sm text-gray-400 dark:text-gray-500 mt-2">Try adjusting your filters</p>
                </div>
              ) : (
                transactionsPage.content.map((txn: any, index: number) => {
                  const Icon = getCategoryIcon(txn.category);
                  
                  return (
                    <motion.div
                      key={txn.id}
                      initial={{ opacity: 0, x: -20 }}
                      animate={{ opacity: 1, x: 0 }}
                      transition={{ delay: 1.1 + index * 0.03 }}
                      whileHover={{ scale: 1.01, x: 5 }}
                      className="border-2 border-gray-200 dark:border-gray-700 rounded-xl p-4 hover:border-primary-300 dark:hover:border-primary-600 hover:shadow-lg transition-all duration-300 bg-gradient-to-r from-white to-gray-50 dark:from-gray-800 dark:to-gray-900"
                    >
                      <div className="flex justify-between items-start gap-4">
                        {/* Left Section */}
                        <div className="flex items-start gap-3 flex-1 min-w-0">
                          <div className={`p-2.5 rounded-xl flex-shrink-0 ${
                            txn.transactionType === 'CREDIT' 
                              ? 'bg-gradient-to-r from-green-100 to-emerald-100 dark:from-green-900/30 dark:to-emerald-900/30' 
                              : 'bg-gradient-to-r from-red-100 to-rose-100 dark:from-red-900/30 dark:to-rose-900/30'
                          }`}>
                            {txn.transactionType === 'CREDIT' 
                              ? <ArrowUpRight className="w-5 h-5 text-green-600 dark:text-green-400" />
                              : <ArrowDownRight className="w-5 h-5 text-red-600 dark:text-red-400" />
                            }
                          </div>
                          <div className="flex-1 min-w-0">
                            <div className="flex items-start justify-between gap-2 mb-1">
                              <p className="font-bold text-gray-800 dark:text-gray-200 break-words">{txn.merchantName?.trim() || txn.bankName || 'Transaction'}</p>
                              {txn.category && (
                                <div className="flex items-center gap-1 bg-gradient-to-r from-primary-100 to-accent-100 dark:from-primary-900/30 dark:to-accent-900/30 px-2 py-0.5 rounded-full flex-shrink-0">
                                  <Icon className="w-3 h-3 text-primary-600 dark:text-primary-400" />
                                  <span className="text-xs font-bold text-primary-700 dark:text-primary-300 whitespace-nowrap">
                                    {txn.category.replace(/_/g, ' ')}
                                  </span>
                                </div>
                              )}
                            </div>
                            <div className="flex flex-wrap gap-x-4 gap-y-1 text-sm text-gray-600 dark:text-gray-400">
                              <span className="flex items-center gap-1">
                                <Calendar className="w-3 h-3" />
                                {txn.transactionDate ? new Date(txn.transactionDate).toLocaleDateString('en-IN', { 
                                  year: 'numeric', 
                                  month: 'short', 
                                  day: 'numeric' 
                                }) : 'N/A'}
                              </span>
                              {txn.paymentMode && (
                                <span className="text-xs font-medium bg-gray-100 dark:bg-gray-700 text-gray-700 dark:text-gray-300 px-2 py-0.5 rounded">
                                  {txn.paymentMode}
                                </span>
                              )}
                              {txn.bankName && (
                                <span className="text-xs text-gray-500 dark:text-gray-400">
                                  {txn.bankName}
                                </span>
                              )}
                            </div>
                            {txn.accountId && (
                              <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">A/c: {txn.accountId}</p>
                            )}
                          </div>
                        </div>
                        
                        {/* Right Section - Amount */}
                        <div className="text-right flex-shrink-0">
                          <p className={`text-xl font-bold whitespace-nowrap ${
                            txn.transactionType === 'CREDIT' ? 'text-green-600 dark:text-green-400' : 'text-red-600 dark:text-red-400'
                          }`}>
                            {txn.transactionType === 'CREDIT' ? '+' : '-'}
                            {formatCurrency(safeNumber(txn.amount))}
                          </p>
                          {txn.balance !== null && txn.balance !== undefined && (
                            <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                              Bal: {formatCurrency(safeNumber(txn.balance))}
                            </p>
                          )}
                        </div>
                      </div>
                    </motion.div>
                  );
                })
              )}
            </div>
            
            {/* Pagination Controls */}
            {transactionsPage && transactionsPage.totalPages > 1 && (
              <div className="mt-6 flex items-center justify-between border-t-2 border-gray-200 dark:border-gray-700 pt-4">
                <div className="text-sm text-gray-600 dark:text-gray-400">
                  Page <span className="font-bold text-gray-900 dark:text-white">{currentPage + 1}</span> of{' '}
                  <span className="font-bold text-gray-900 dark:text-white">{transactionsPage.totalPages}</span>
                  {' '}({transactionsPage.totalElements} total transactions)
                </div>
                
                <div className="flex items-center gap-2">
                  <button
                    onClick={() => {
                      setCurrentPage(0);
                      window.scrollTo({ top: 0, behavior: 'smooth' });
                    }}
                    disabled={currentPage === 0}
                    className="px-3 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-lg font-semibold text-sm text-gray-700 dark:text-gray-300 hover:border-primary-500 hover:shadow-md transition-all disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:border-gray-200 dark:disabled:hover:border-gray-700"
                  >
                    First
                  </button>
                  
                  <button
                    onClick={() => {
                      setCurrentPage(prev => Math.max(0, prev - 1));
                      window.scrollTo({ top: 0, behavior: 'smooth' });
                    }}
                    disabled={currentPage === 0}
                    className="flex items-center gap-1 px-3 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-lg font-semibold text-sm text-gray-700 dark:text-gray-300 hover:border-primary-500 hover:shadow-md transition-all disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:border-gray-200 dark:disabled:hover:border-gray-700"
                  >
                    <ChevronLeft className="w-4 h-4" />
                    Previous
                  </button>
                  
                  <div className="flex items-center gap-1">
                    {[...Array(Math.min(5, transactionsPage.totalPages))].map((_, idx) => {
                      let pageNum;
                      if (transactionsPage.totalPages <= 5) {
                        pageNum = idx;
                      } else if (currentPage < 3) {
                        pageNum = idx;
                      } else if (currentPage > transactionsPage.totalPages - 4) {
                        pageNum = transactionsPage.totalPages - 5 + idx;
                      } else {
                        pageNum = currentPage - 2 + idx;
                      }
                      
                      return (
                        <button
                          key={pageNum}
                          onClick={() => {
                            setCurrentPage(pageNum);
                            window.scrollTo({ top: 0, behavior: 'smooth' });
                          }}
                          className={`w-10 h-10 rounded-lg font-semibold text-sm transition-all ${
                            currentPage === pageNum
                              ? 'bg-gradient-to-r from-primary-500 to-accent-500 text-white shadow-md'
                              : 'bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 text-gray-700 dark:text-gray-300 hover:border-primary-500 hover:shadow-md'
                          }`}
                        >
                          {pageNum + 1}
                        </button>
                      );
                    })}
                  </div>
                  
                  <button
                    onClick={() => {
                      setCurrentPage(prev => Math.min(transactionsPage.totalPages - 1, prev + 1));
                      window.scrollTo({ top: 0, behavior: 'smooth' });
                    }}
                    disabled={currentPage >= transactionsPage.totalPages - 1}
                    className="flex items-center gap-1 px-3 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-lg font-semibold text-sm text-gray-700 dark:text-gray-300 hover:border-primary-500 hover:shadow-md transition-all disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:border-gray-200 dark:disabled:hover:border-gray-700"
                  >
                    Next
                    <ChevronRight className="w-4 h-4" />
                  </button>
                  
                  <button
                    onClick={() => {
                      setCurrentPage(transactionsPage.totalPages - 1);
                      window.scrollTo({ top: 0, behavior: 'smooth' });
                    }}
                    disabled={currentPage >= transactionsPage.totalPages - 1}
                    className="px-3 py-2 bg-white dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-lg font-semibold text-sm text-gray-700 dark:text-gray-300 hover:border-primary-500 hover:shadow-md transition-all disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:border-gray-200 dark:disabled:hover:border-gray-700"
                  >
                    Last
                  </button>
                </div>
              </div>
            )}
          </motion.div>
        </>
      )}
    </div>
  );
};

export default TransactionsPage;
