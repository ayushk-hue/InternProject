import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { userService } from '../services/userService';
import { toast } from 'sonner';
import {
  Sparkles,
  Send,
  Upload,
  TrendingUp,
  TrendingDown,
  Wallet,
  PieChart,
  FileText,
  AlertCircle,
  CheckCircle,
  XCircle,
  Filter,
  Download,
  BarChart3,
  ChevronRight,
  Search,
  Bell,
  CreditCard,
  DollarSign,
  Calendar,
  Tag,
  Activity,
  FileUp,
} from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';
import type { ParsedSMSResponse, BulkSMSMessage, Transaction, RegexRequest } from '../types';

/**
 * User Dashboard - Personal finance management interface for USER role.
 * 
 * WHY: Users need a simple interface to:
 * 1. Parse SMS messages (single or bulk) to create transactions automatically
 * 2. Request new regex templates when encountering unknown SMS formats
 * 3. View and filter their personal transaction history
 * 4. Track their template requests status
 * 
 * Unlike Maker/Checker dashboards, this focuses on personal finance tracking
 * rather than template creation and approval workflows.
 */
const UserDashboard: React.FC = () => {
  // WHY: Query client for cache invalidation across all pages
  const queryClient = useQueryClient();
  
  // WHY: Separate state for single vs bulk parsing modes
  // Users can switch between modes to parse one SMS or multiple at once
  const [rawSms, setRawSms] = useState('');
  const [senderAddress, setSenderAddress] = useState('');
  const [parsedResult, setParsedResult] = useState<ParsedSMSResponse | null>(null);
  const [loading, setLoading] = useState(false);
  
  const [bulkMode, setBulkMode] = useState(false);
  const [bulkSMS, setBulkSMS] = useState('');
  const [bulkLoading, setBulkLoading] = useState(false);
  const [bulkResults, setBulkResults] = useState<any>(null);
  
  // WHY: Filter state for transaction list - allows users to filter by type/category
  // Pagination state for handling large transaction lists efficiently
  const [filterType, setFilterType] = useState<string>('');
  const [filterCategory, setFilterCategory] = useState<string>('');
  const [currentPage, setCurrentPage] = useState(0);
  
  // WHY: Use React Query for data fetching - provides caching, refetching, and loading states
  // Query keys include filters so cache updates when filters change
  const { data: summary, refetch: refetchSummary } = useQuery({
    queryKey: ['userSummary'],
    queryFn: () => userService.getUserSummary(),
  });
  
  const { data: stats } = useQuery({
    queryKey: ['userStats'],
    queryFn: () => userService.getUserStats(),
  });
  
  // WHY: Include filters in query key so React Query refetches when filters change
  // Using consistent cache key with TransactionsPage to ensure data syncs across pages
  // Pattern: ['user-transactions', isUser, dateFrom, dateTo, categoryFilter, typeFilter, currentPage, pageSize]
  const { data: transactions, refetch: refetchTransactions } = useQuery({
    queryKey: ['user-transactions', true, undefined, undefined, filterCategory, filterType, currentPage, 20],
    queryFn: () => userService.getUserTransactions(currentPage, 20, filterType || undefined, filterCategory || undefined),
  });
  
  const { data: regexRequests } = useQuery({
    queryKey: ['regexRequests'],
    queryFn: () => userService.getMyRegexRequests(),
  });

  // WHY: Sample SMS helps users understand the expected format
  // Useful for testing and onboarding new users
  const fillSampleSMS = () => {
    setRawSms('Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No: 60123456789');
    setSenderAddress('AD-HDFCBK');
    setParsedResult(null);
  };

  /**
   * Parse single SMS message and create transaction if successful.
   * 
   * WHY: Unlike maker workflow, user parsing creates transactions immediately
   * without checker approval. This provides instant feedback and better UX.
   */
  const handleParseSMS = async () => {
    if (!rawSms?.trim() || !senderAddress?.trim()) {
      toast.error('Please provide SMS text and sender address');
      return;
    }

    setLoading(true);
    setParsedResult(null);
    try {
      console.log('[UserDashboard] Parsing SMS:', { rawSms: rawSms.substring(0, 50) + '...', senderAddress });
      const result = await userService.parseSMS({ rawSms: rawSms.trim(), senderAddress: senderAddress.trim() });
      console.log('[UserDashboard] Parse result:', result);
      setParsedResult(result);
      
      if (result.matchStatus === 'MATCHED') {
        toast.success('✨ SMS parsed and transaction created!');
        console.log('[UserDashboard] Invalidating queries...');
        // WHY: Invalidate ALL transaction queries to ensure updates across all pages
        // This works even with different filter values or pagination settings
        await queryClient.invalidateQueries({ queryKey: ['user-transactions'] });
        await queryClient.invalidateQueries({ queryKey: ['userSummary'] });
        await queryClient.invalidateQueries({ queryKey: ['financial-summary'] });
        console.log('[UserDashboard] Queries invalidated successfully');
        // WHY: Keep SMS text visible so user can verify what was parsed
      } else {
        toast.warning(result.message || 'No matching template found');
      }
    } catch (error) {
      console.error('[UserDashboard] Parse error:', error);
      toast.error('Failed to parse SMS');
    } finally {
      setLoading(false);
    }
  };

  /**
   * Parse bulk input where each record is: (multi-line SMS text) followed by " | " and sender code.
   * Example: "Alert: Your A/c...\nvia UPI to ZOMATO. | AD-HDFCBK\nDear Customer..."
   */
  const parseBulkFormat = (text: string): BulkSMSMessage[] => {
    const messages: BulkSMSMessage[] = [];
    const segments = text.split(' | ');
    let currentSms = segments[0]?.trim() ?? '';
    for (let i = 1; i < segments.length; i++) {
      const part = segments[i];
      const newlineIdx = part.indexOf('\n');
      let sender: string;
      let nextSms: string;
      if (newlineIdx >= 0) {
        sender = part.substring(0, newlineIdx).trim();
        nextSms = part.substring(newlineIdx + 1).trim();
      } else {
        sender = part.trim();
        nextSms = '';
      }
      if (currentSms && sender) {
        messages.push({ rawSms: currentSms, senderAddress: sender });
      }
      currentSms = nextSms;
    }
    return messages;
  };

  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const allowed = ['text/plain', 'text/csv', 'application/csv'];
    if (!allowed.includes(file.type) && !file.name.match(/\.(txt|csv)$/i)) {
      toast.error('Please upload a .txt or .csv file');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const text = (reader.result as string) || '';
      setBulkSMS(text);
      const count = parseBulkFormat(text).length;
      toast.success(count ? `Loaded ${file.name} (${count} message${count === 1 ? '' : 's'})` : `Loaded ${file.name}. Use format: SMS text | SENDER`);
    };
    reader.readAsText(file, 'UTF-8');
    e.target.value = '';
  };

  const handleBulkParse = async () => {
    if (!bulkSMS.trim()) {
      toast.error('Please provide SMS messages or upload a file');
      return;
    }

    const messages = parseBulkFormat(bulkSMS);

    if (messages.length === 0) {
      toast.error('No valid messages found. Use format: SMS_TEXT | SENDER (separator: space-pipe-space). SMS can be multi-line.');
      return;
    }

    setBulkLoading(true);
    setBulkResults(null);
    try {
      const result = await userService.parseBulkSMS({ messages });
      setBulkResults(result);
      const total = result.totalProcessed ?? result.results?.length ?? messages.length;
      const success = result.successCount ?? result.results?.filter((r: any) => r.success).length ?? 0;
      const failed = result.failedCount ?? result.results?.filter((r: any) => !r.success).length ?? 0;
      toast.success(`Processed ${total} messages: ${success} successful, ${failed} failed`);
      if (success > 0) {
        // WHY: Invalidate ALL transaction queries to ensure updates across all pages
        queryClient.invalidateQueries({ queryKey: ['user-transactions'] });
        queryClient.invalidateQueries({ queryKey: ['userSummary'] });
        queryClient.invalidateQueries({ queryKey: ['financial-summary'] });
      }
    } catch (error) {
      toast.error('Failed to process bulk SMS');
    } finally {
      setBulkLoading(false);
    }
  };

  // Note: Template requests are now auto-created by backend when no template is found
  // No manual request action needed from users

  // Format currency
  const formatCurrency = (amount: number | null | undefined) => {
    if (amount == null || Number.isNaN(Number(amount))) return '₹0';
    return `₹${Number(amount).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: -20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5 }}
      >
        <h1 className="text-3xl font-bold text-gradient">User Dashboard</h1>
        <p className="text-gray-600 dark:text-gray-300 mt-2 font-medium">Parse your SMS messages and manage your transactions</p>
      </motion.div>


      {/* SMS Parser Section */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.5 }}
        className="glass-effect rounded-3xl p-8 shadow-xl border border-white/20"
      >
        <div className="flex items-center justify-between mb-6">
          <div className="flex items-center gap-3">
            <div className="bg-gradient-to-br from-primary-500 to-emerald-500 p-3 rounded-xl shadow-lg">
              <Sparkles className="w-6 h-6 text-white" />
            </div>
            <div>
              <h2 className="text-2xl font-bold text-gray-900 dark:text-white">SMS Parser</h2>
              <p className="text-sm text-gray-600 dark:text-gray-400">
                Parse banking SMS (same templates as Maker). Matched SMS create transactions automatically.
              </p>
            </div>
          </div>
          
          <div className="flex gap-2">
            <button
              onClick={() => {
                setBulkMode(false);
                setBulkResults(null);
              }}
              className={`px-4 py-2 rounded-xl font-semibold transition-all ${
                !bulkMode
                  ? 'bg-gradient-to-r from-primary-600 to-emerald-600 text-white shadow-lg'
                  : 'bg-gray-200 dark:bg-gray-700 text-gray-700 dark:text-gray-300'
              }`}
            >
              Single
            </button>
            <button
              onClick={() => {
                setBulkMode(true);
                setParsedResult(null);
              }}
              className={`px-4 py-2 rounded-xl font-semibold transition-all ${
                bulkMode
                  ? 'bg-gradient-to-r from-primary-600 to-emerald-600 text-white shadow-lg'
                  : 'bg-gray-200 dark:bg-gray-700 text-gray-700 dark:text-gray-300'
              }`}
            >
              Bulk
            </button>
          </div>
        </div>

        {/* Single Mode */}
        {!bulkMode && (
          <div className="space-y-5">
            <div className="mb-4">
              <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">
                Sender Address
              </label>
              <input
                type="text"
                value={senderAddress}
                onChange={(e) => setSenderAddress(e.target.value)}
                className="w-full px-4 py-3 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 transition-all duration-300 outline-none text-gray-900 dark:text-white placeholder:text-gray-500"
                placeholder="e.g., AD-HDFCBK"
              />
            </div>

            <div className="flex items-center justify-between mb-2">
              <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300">
                SMS Text
              </label>
              <button
                type="button"
                onClick={fillSampleSMS}
                className="text-xs font-semibold text-primary-600 dark:text-primary-400 hover:underline"
              >
                Try sample SMS
              </button>
            </div>
            <textarea
              value={rawSms}
              onChange={(e) => setRawSms(e.target.value)}
              rows={4}
              className="w-full px-4 py-3 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 transition-all duration-300 outline-none resize-none text-gray-900 dark:text-white placeholder:text-gray-500 mb-4"
              placeholder="Paste your banking SMS here..."
            />

            <motion.button
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
              onClick={handleParseSMS}
              disabled={loading}
              className="btn-primary flex items-center justify-center space-x-2 w-full"
            >
              {loading ? (
                <>
                  <motion.div
                    animate={{ rotate: 360 }}
                    transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                    className="w-5 h-5 border-2 border-white border-t-transparent rounded-full"
                  />
                  <span>Parsing...</span>
                </>
              ) : (
                <>
                  <Send className="w-5 h-5" />
                  <span>Parse SMS</span>
                </>
              )}
            </motion.button>

            {/* Parsed Result */}
            <AnimatePresence>
              {parsedResult && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  exit={{ opacity: 0, height: 0 }}
                  className="mt-6 border-t-2 border-gray-200 dark:border-gray-700 pt-6"
                >
                  {parsedResult.matchStatus === 'MATCHED' ? (
                    <div className="bg-gradient-to-r from-green-50 to-emerald-50 dark:from-green-900/20 dark:to-emerald-900/20 border-2 border-green-300 dark:border-green-700/50 rounded-xl p-5">
                      <div className="flex items-center justify-between gap-3 mb-4">
                        <div className="flex items-center gap-3">
                          <CheckCircle className="w-6 h-6 text-green-600 dark:text-green-400" />
                          <div>
                            <p className="text-green-800 dark:text-green-300 font-bold text-lg">
                              Successfully Parsed!
                            </p>
                            <p className="text-green-700 dark:text-green-400 text-sm">
                              {parsedResult.message}
                            </p>
                          </div>
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            setRawSms('');
                            setSenderAddress('');
                            setParsedResult(null);
                          }}
                          className="text-sm font-semibold text-primary-600 dark:text-primary-400 hover:underline whitespace-nowrap"
                        >
                          Clear & parse another
                        </button>
                      </div>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3 mt-4">
                        {Object.entries(parsedResult.extractedFields || {}).map(([key, value]) => (
                          <div
                            key={key}
                            className="bg-white dark:bg-gray-800 p-4 rounded-xl border-2 border-green-200 dark:border-green-700/50"
                          >
                            <div className="text-xs font-bold text-green-600 dark:text-green-400 uppercase tracking-wider mb-1">
                              {key}
                            </div>
                            <div className="text-lg font-bold text-gray-900 dark:text-white">
                              {String(value)}
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  ) : (
                    <div className="space-y-4">
                      <div className="bg-orange-50 dark:bg-orange-900/20 border-2 border-orange-300 dark:border-orange-700/50 rounded-xl p-5">
                        <div className="flex items-start gap-3">
                          <AlertCircle className="w-6 h-6 text-orange-600 dark:text-orange-400 flex-shrink-0 mt-0.5" />
                          <div className="flex-1">
                            <p className="text-orange-800 dark:text-orange-300 font-bold mb-2">
                              Parsing Failed
                            </p>
                            <p className="text-orange-700 dark:text-orange-400 text-sm whitespace-pre-line">
                              {parsedResult.message}
                            </p>
                          </div>
                        </div>
                      </div>
                    </div>
                  )}
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        )}

        {/* Bulk Mode */}
        {bulkMode && (
          <div className="space-y-5">
            <div>
              <div className="flex items-center justify-between gap-2 mb-2">
                <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300">
                  Bulk SMS Messages
                </label>
                <label className="flex items-center gap-2 px-4 py-2 rounded-xl bg-primary-100 dark:bg-primary-900/40 text-primary-700 dark:text-primary-300 font-semibold text-sm cursor-pointer hover:bg-primary-200 dark:hover:bg-primary-800/50 transition-colors border-2 border-primary-300 dark:border-primary-700">
                  <FileUp className="w-4 h-4" />
                  Upload file (.txt / .csv)
                  <input
                    type="file"
                    accept=".txt,.csv,text/plain,text/csv"
                    onChange={handleFileUpload}
                    className="hidden"
                  />
                </label>
              </div>
              <textarea
                value={bulkSMS}
                onChange={(e) => setBulkSMS(e.target.value)}
                rows={12}
                className="w-full px-4 py-3 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 transition-all duration-300 outline-none resize-none text-gray-900 dark:text-white placeholder:text-gray-500 font-mono text-sm"
                placeholder={`Format: (SMS text can be multi-line) then " | " then SENDER

Example:
Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26
via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No:
60123456789 | AD-HDFCBK
Dear Customer, your Acct XX101 credited with INR 50,000.00 on
01-Jan-26. Info: NEFT-Salary. Total Avl Bal: INR 62,000.00. | AX-ICICIB`}
              />
              <p className="text-xs text-gray-500 dark:text-gray-400 mt-2">
                💡 Each record: SMS text (multi-line OK) followed by <strong> space | space </strong> and sender code (e.g. AD-HDFCBK). Paste or upload a .txt/.csv file.
              </p>
            </div>

            <motion.button
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
              onClick={handleBulkParse}
              disabled={bulkLoading}
              className="btn-primary flex items-center justify-center space-x-2 w-full"
            >
              {bulkLoading ? (
                <>
                  <motion.div
                    animate={{ rotate: 360 }}
                    transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                    className="w-5 h-5 border-2 border-white border-t-transparent rounded-full"
                  />
                  <span>Processing...</span>
                </>
              ) : (
                <>
                  <Upload className="w-5 h-5" />
                  <span>Parse Bulk SMS</span>
                </>
              )}
            </motion.button>

            {/* Bulk Results */}
            <AnimatePresence>
              {bulkResults && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  exit={{ opacity: 0, height: 0 }}
                  className="mt-6 border-t-2 border-gray-200 dark:border-gray-700 pt-6"
                >
                  <div className="bg-gradient-to-r from-primary-50 to-emerald-50 dark:from-primary-900/20 dark:to-emerald-900/20 border-2 border-primary-300 dark:border-primary-700/50 rounded-xl p-5 mb-4">
                    <h3 className="font-bold text-lg text-gray-900 dark:text-white mb-3">
                      Processing Summary
                    </h3>
                    <div className="grid grid-cols-3 gap-4">
                      <div className="text-center">
                        <div className="text-2xl font-bold text-gray-900 dark:text-white">
                          {bulkResults.totalProcessed ?? bulkResults.results?.length ?? 0}
                        </div>
                        <div className="text-sm text-gray-600 dark:text-gray-400">Total</div>
                      </div>
                      <div className="text-center">
                        <div className="text-2xl font-bold text-green-600 dark:text-green-400">
                          {bulkResults.successCount ?? bulkResults.results?.filter((r: any) => r.success).length ?? 0}
                        </div>
                        <div className="text-sm text-gray-600 dark:text-gray-400">Success</div>
                      </div>
                      <div className="text-center">
                        <div className="text-2xl font-bold text-red-600 dark:text-red-400">
                          {bulkResults.failedCount ?? bulkResults.results?.filter((r: any) => !r.success).length ?? 0}
                        </div>
                        <div className="text-sm text-gray-600 dark:text-gray-400">Failed</div>
                      </div>
                    </div>
                  </div>

                  <div className="space-y-2 max-h-96 overflow-y-auto">
                    {(bulkResults.results || []).map((result: any) => (
                      <div
                        key={result.index}
                        className={`p-4 rounded-xl border-2 ${
                          result.success
                            ? 'bg-green-50 dark:bg-green-900/20 border-green-300 dark:border-green-700/50'
                            : 'bg-red-50 dark:bg-red-900/20 border-red-300 dark:border-red-700/50'
                        }`}
                      >
                        <div className="flex items-center gap-2">
                          {result.success ? (
                            <CheckCircle className="w-5 h-5 text-green-600 dark:text-green-400 flex-shrink-0" />
                          ) : (
                            <XCircle className="w-5 h-5 text-red-600 dark:text-red-400 flex-shrink-0" />
                          )}
                          <div className="flex-1">
                            <span className="font-bold text-sm">SMS #{result.index}</span>
                            {result.success ? (
                              <span className="text-green-700 dark:text-green-300 text-sm ml-2">
                                Parsed successfully
                              </span>
                            ) : (
                              <p className="text-red-700 dark:text-red-300 text-sm mt-1">
                                {result.errorMessage}
                              </p>
                            )}
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        )}
      </motion.div>

      {/* Transactions Section */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.6 }}
        className="glass-effect rounded-3xl p-8 shadow-xl border border-white/20"
      >
        <div className="flex items-center justify-between mb-6">
          <div className="flex items-center gap-3">
            <div className="bg-gradient-to-br from-primary-500 to-emerald-500 p-3 rounded-xl shadow-lg">
              <FileText className="w-6 h-6 text-white" />
            </div>
            <div>
              <h2 className="text-2xl font-bold text-gray-900 dark:text-white">My Transactions</h2>
              <p className="text-sm text-gray-600 dark:text-gray-400">
                View and manage your transactions
              </p>
            </div>
          </div>
          
          {/* Filters */}
          <div className="flex gap-2">
            <select
              value={filterType}
              onChange={(e) => setFilterType(e.target.value)}
              className="px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl text-sm font-semibold focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none text-gray-900 dark:text-white"
            >
              <option value="">All Types</option>
              <option value="DEBIT">Debit</option>
              <option value="CREDIT">Credit</option>
              <option value="BILL">Bill</option>
            </select>
            
            <select
              value={filterCategory}
              onChange={(e) => setFilterCategory(e.target.value)}
              className="px-4 py-2 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl text-sm font-semibold focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none text-gray-900 dark:text-white"
            >
              <option value="">All Categories</option>
              <option value="FOOD_DELIVERY">Food</option>
              <option value="SHOPPING">Shopping</option>
              <option value="ENTERTAINMENT">Entertainment</option>
              <option value="TRANSPORT">Transport</option>
              <option value="UTILITIES">Utilities</option>
              <option value="OTHER">Other</option>
            </select>
          </div>
        </div>

        <div className="space-y-3">
          {transactions?.content?.length === 0 ? (
            <div className="text-center py-12">
              <div className="inline-flex items-center justify-center w-16 h-16 bg-gray-100 dark:bg-gray-800 rounded-full mb-4">
                <FileText className="w-8 h-8 text-gray-400" />
              </div>
              <p className="text-gray-500 dark:text-gray-400 font-medium">
                No transactions yet. Parse some SMS to get started!
              </p>
            </div>
          ) : (
            <>
              <p className="text-sm text-gray-600 dark:text-gray-400 font-medium">
                Showing {(currentPage * (transactions?.size ?? 20)) + 1}–{Math.min((currentPage + 1) * (transactions?.size ?? 20), transactions?.totalElements ?? 0)} of {transactions?.totalElements ?? 0} transactions
              </p>
              {transactions?.content.map((txn: Transaction, index: number) => (
              <motion.div
                key={txn.id}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: index * 0.05 }}
                className="bg-white dark:bg-gray-800 rounded-xl p-5 border-2 border-gray-200 dark:border-gray-700 hover:border-primary-400 dark:hover:border-primary-500 transition-all duration-300 shadow-md hover:shadow-xl"
              >
                <div className="flex items-start justify-between">
                  <div className="flex-1">
                    <div className="flex items-center gap-3 mb-2">
                      <div className={`px-3 py-1 rounded-lg text-xs font-bold ${
                        txn.transactionType === 'CREDIT'
                          ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400'
                          : txn.transactionType === 'BILL'
                          ? 'bg-amber-100 dark:bg-amber-900/30 text-amber-700 dark:text-amber-400'
                          : 'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-400'
                      }`}>
                        {txn.transactionType}
                      </div>
                      
                      {txn.category && (
                        <div className="px-3 py-1 rounded-lg text-xs font-bold bg-primary-100 dark:bg-primary-900/30 text-primary-700 dark:text-primary-400">
                          <Tag className="w-3 h-3 inline mr-1" />
                          {txn.category}
                        </div>
                      )}
                    </div>
                    
                    <div className="space-y-1">
                      {(txn.merchantName && txn.merchantName.trim()) ? (
                        <p className="text-gray-900 dark:text-white font-semibold break-words">
                          {txn.merchantName.trim()}
                        </p>
                      ) : txn.rawSms ? (
                        <p className="text-gray-600 dark:text-gray-400 text-sm line-clamp-2 break-words">
                          {txn.rawSms}
                        </p>
                      ) : null}
                      {txn.bankName && (
                        <p className="text-gray-600 dark:text-gray-400 text-sm">
                          {txn.bankName}
                          {txn.accountId && ` • ${txn.accountId}`}
                        </p>
                      )}
                      {txn.paymentMode && (
                        <p className="text-gray-500 dark:text-gray-500 text-xs">
                          via {txn.paymentMode}
                        </p>
                      )}
                    </div>
                  </div>
                  
                  <div className="text-right">
                    <div className={`text-2xl font-bold ${
                      txn.transactionType === 'CREDIT'
                        ? 'text-green-600 dark:text-green-400'
                        : 'text-red-600 dark:text-red-400'
                    }`}>
                      {txn.transactionType === 'CREDIT' ? '+' : '-'}
                      {formatCurrency(txn.amount)}
                    </div>
                    {txn.balance !== undefined && txn.balance !== null && (
                      <p className="text-gray-500 dark:text-gray-400 text-sm mt-1">
                        Bal: {formatCurrency(txn.balance)}
                      </p>
                    )}
                    {txn.transactionDate && (
                      <p className="text-gray-400 dark:text-gray-500 text-xs mt-1">
                        <Calendar className="w-3 h-3 inline mr-1" />
                        {txn.transactionDate}
                      </p>
                    )}
                  </div>
                </div>
              </motion.div>
            ))}
            </>
          )}
        </div>

        {/* Pagination */}
        {transactions && transactions.totalPages > 1 && (
          <div className="flex justify-center gap-2 mt-6">
            <button
              onClick={() => setCurrentPage(Math.max(0, currentPage - 1))}
              disabled={currentPage === 0}
              className="px-4 py-2 bg-gray-200 dark:bg-gray-700 text-gray-700 dark:text-gray-300 rounded-xl font-semibold disabled:opacity-50 hover:bg-gray-300 dark:hover:bg-gray-600 transition-all"
            >
              Previous
            </button>
            <span className="px-4 py-2 text-gray-700 dark:text-gray-300 font-semibold">
              Page {currentPage + 1} of {transactions.totalPages}
            </span>
            <button
              onClick={() => setCurrentPage(Math.min(transactions.totalPages - 1, currentPage + 1))}
              disabled={currentPage === transactions.totalPages - 1}
              className="px-4 py-2 bg-gray-200 dark:bg-gray-700 text-gray-700 dark:text-gray-300 rounded-xl font-semibold disabled:opacity-50 hover:bg-gray-300 dark:hover:bg-gray-600 transition-all"
            >
              Next
            </button>
          </div>
        )}
      </motion.div>

      {/* Regex Requests Section */}
      {regexRequests && regexRequests.length > 0 && (
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.7 }}
          className="glass-effect rounded-3xl p-8 shadow-xl border border-white/20"
        >
          <div className="flex items-center gap-3 mb-6">
            <div className="bg-gradient-to-br from-orange-500 to-red-600 p-3 rounded-xl shadow-lg">
              <Bell className="w-6 h-6 text-white" />
            </div>
            <div>
              <h2 className="text-2xl font-bold text-gray-900 dark:text-white">My Template Requests</h2>
              <p className="text-sm text-gray-600 dark:text-gray-400">
                Track your regex template requests
              </p>
            </div>
          </div>

          <div className="space-y-3">
            {regexRequests.map((request: RegexRequest, index: number) => (
              <motion.div
                key={request.id}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: index * 0.05 }}
                className="bg-white dark:bg-gray-800 rounded-xl p-5 border-2 border-gray-200 dark:border-gray-700"
              >
                <div className="flex items-center justify-between">
                  <div className="flex-1">
                    <div className="flex items-center gap-2 mb-2">
                      <span className="font-bold text-gray-900 dark:text-white">
                        {request.senderAddress}
                      </span>
                      <span className={`px-2 py-1 rounded text-xs font-bold ${
                        request.status === 'PENDING'
                          ? 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-400'
                          : request.status === 'FULFILLED'
                          ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400'
                          : 'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-400'
                      }`}>
                        {request.status}
                      </span>
                    </div>
                    <p className="text-gray-600 dark:text-gray-400 text-sm">
                      Requested: {request.requestedAt && new Date(request.requestedAt).toLocaleDateString()}
                    </p>
                  </div>
                </div>
              </motion.div>
            ))}
          </div>
        </motion.div>
      )}
    </div>
  );
};

export default UserDashboard;
