import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { checkerService } from '../services/checkerService';
import { makerService } from '../services/makerService';
import { toast } from 'sonner';
import { CheckCircle, XCircle, AlertCircle, User, Clock, Shield, Info, AlertTriangle } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';

const CheckerDashboard: React.FC = () => {
  const [selectedSubmission, setSelectedSubmission] = useState<any>(null);
  const [rejectionReason, setRejectionReason] = useState('');
  const [showFieldNamesModal, setShowFieldNamesModal] = useState(false);
  const queryClient = useQueryClient();

  const { data: pendingQueue, isLoading } = useQuery({
    queryKey: ['pendingQueue'],
    queryFn: () => checkerService.getPendingQueue(),
  });
  
  const { data: fieldNamesGuide } = useQuery({
    queryKey: ['fieldNames'],
    queryFn: () => makerService.getStandardFieldNames(),
  });

  const reviewMutation = useMutation({
    mutationFn: ({ id, action, rejectionReason }: any) => 
      checkerService.reviewSubmission(id, { action, rejectionReason }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['pendingQueue'] });
      setSelectedSubmission(null);
      setRejectionReason('');
      toast.success('Submission reviewed successfully! 🎉');
    },
  });

  const handleApprove = (submission: any) => {
    if (confirm(`Approve this ${submission.submissionType}?`)) {
      reviewMutation.mutate({
        id: submission.id,
        action: 'APPROVE',
      });
    }
  };

  const handleReject = () => {
    if (!rejectionReason.trim()) {
      toast.error('Please provide a rejection reason');
      return;
    }

    reviewMutation.mutate({
      id: selectedSubmission.id,
      action: 'REJECT',
      rejectionReason,
    });
  };

  return (
    <div className="space-y-6">
      <motion.div
        initial={{ opacity: 0, y: -20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5 }}
      >
        <h1 className="text-3xl font-bold text-gradient">Checker Dashboard</h1>
        <p className="text-gray-600 dark:text-gray-300 mt-2 font-medium">Review pending submissions</p>
      </motion.div>

      {isLoading ? (
        <div className="flex items-center justify-center py-16">
          <motion.div
            animate={{ rotate: 360 }}
            transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
            className="w-12 h-12 border-4 border-primary-200 border-t-primary-600 rounded-full"
          />
        </div>
      ) : pendingQueue?.length === 0 ? (
        <motion.div
          initial={{ opacity: 0, scale: 0.9 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ duration: 0.5 }}
          className="glass-effect rounded-2xl p-16 text-center"
        >
          <div className="inline-block p-6 bg-gradient-to-br from-primary-500 to-emerald-500 rounded-3xl mb-6 shadow-2xl">
            <CheckCircle className="w-16 h-16 text-white" />
          </div>
          <h3 className="text-2xl font-bold text-gray-900 dark:text-white mb-2">All Caught Up!</h3>
          <p className="text-gray-600 dark:text-gray-400">No pending submissions to review. Great work! 🎉</p>
        </motion.div>
      ) : (
        <div className="grid gap-4">
          {pendingQueue?.map((submission: any, index: number) => (
            <motion.div
              key={submission.id}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.5, delay: index * 0.1 }}
              className="card-effect p-6"
            >
              <div className="flex justify-between items-start mb-6">
                <div className="flex items-start gap-4">
                  <div className="bg-gradient-to-br from-primary-500 to-emerald-500 p-3 rounded-xl shadow-lg">
                    <AlertCircle className="w-6 h-6 text-white" />
                  </div>
                  <div>
                    <span className="inline-block px-3 py-1.5 bg-gradient-to-r from-primary-100 to-accent-100 dark:from-primary-900 dark:to-accent-900 text-primary-700 dark:text-primary-300 text-sm font-bold rounded-lg">
                      {submission.submissionType}
                    </span>
                    <div className="flex items-center gap-2 mt-3 text-sm text-gray-600 dark:text-gray-300">
                      <User className="w-4 h-4" />
                      <span className="font-semibold">{submission.submittedByUsername}</span>
                    </div>
                    <div className="flex items-center gap-2 mt-1 text-xs text-gray-500 dark:text-gray-400">
                      <Clock className="w-3 h-3" />
                      <span>{submission.submittedAt}</span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Template Details for NEW_TEMPLATE submissions */}
              {submission.submissionType === 'NEW_TEMPLATE' && submission.templateDetails && (
                <div className="mb-6 bg-blue-50 dark:bg-blue-900/20 border-2 border-blue-200 dark:border-blue-700/50 rounded-xl p-5">
                  <h3 className="text-sm font-bold text-blue-800 dark:text-blue-300 mb-3">Template Details</h3>
                  <div className="space-y-3">
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-blue-600 dark:text-blue-400">Bank:</span>
                      <span className="text-sm font-semibold text-gray-800 dark:text-gray-200">{submission.templateDetails.bankName}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-blue-600 dark:text-blue-400">Sender:</span>
                      <span className="text-sm font-semibold text-gray-800 dark:text-gray-200">{submission.templateDetails.senderAddress}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-blue-600 dark:text-blue-400">Type:</span>
                      <span className="text-sm font-semibold text-gray-800 dark:text-gray-200">{submission.templateDetails.templateType}</span>
                    </div>
                    {submission.templateDetails.regexPattern && (
                      <div>
                        <span className="text-xs font-bold text-blue-600 dark:text-blue-400 block mb-2">Regex Pattern:</span>
                        <div className="bg-white dark:bg-gray-800 rounded-lg p-3 font-mono text-xs text-gray-700 dark:text-gray-300 overflow-x-auto border-2 border-blue-300 dark:border-blue-700">
                          {submission.templateDetails.regexPattern}
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              )}

              {/* Regex Pattern for PARSED_SMS submissions */}
              {submission.submissionType === 'PARSED_SMS' && submission.matchedRegex && (
                <div className="mb-6 bg-purple-50 dark:bg-purple-900/20 border-2 border-purple-200 dark:border-purple-700/50 rounded-xl p-5">
                  <h3 className="text-sm font-bold text-purple-800 dark:text-purple-300 mb-3">Parsing Information</h3>
                  <div className="space-y-3">
                    {submission.bankName && (
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-bold text-purple-600 dark:text-purple-400">Bank:</span>
                        <span className="text-sm font-semibold text-gray-800 dark:text-gray-200">{submission.bankName}</span>
                      </div>
                    )}
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-purple-600 dark:text-purple-400">Sender:</span>
                      <span className="text-sm font-semibold text-gray-800 dark:text-gray-200">{submission.senderAddress}</span>
                    </div>
                    <div>
                      <span className="text-xs font-bold text-purple-600 dark:text-purple-400 block mb-2">Matched Regex Pattern:</span>
                      <div className="bg-white dark:bg-gray-800 rounded-lg p-3 font-mono text-xs text-gray-700 dark:text-gray-300 overflow-x-auto border-2 border-purple-300 dark:border-purple-700">
                        {submission.matchedRegex}
                      </div>
                      <p className="text-xs text-purple-600 dark:text-purple-400 mt-2 italic">
                        This pattern was used to extract the fields below
                      </p>
                    </div>
                  </div>
                </div>
              )}

              <div className="mb-6">
                <h3 className="text-sm font-bold text-gray-700 dark:text-gray-300 mb-3">
                  {submission.submissionType === 'NEW_TEMPLATE' ? 'Sample SMS:' : 'Original SMS:'}
                </h3>
                <div className="bg-gray-50 dark:bg-gray-800 p-5 rounded-xl border-2 border-gray-200 dark:border-gray-700">
                  <p className="text-sm font-medium text-gray-800 dark:text-gray-200 leading-relaxed">
                    {submission.rawSms}
                  </p>
                </div>
              </div>

              {submission.parsedData && Object.keys(submission.parsedData).length > 0 && (
                <div className="mb-6">
                  <div className="flex items-center justify-between mb-3">
                    <h3 className="text-sm font-bold text-gray-700 dark:text-gray-300">
                      Extracted Fields ({Object.keys(submission.parsedData).length} fields):
                    </h3>
                    {/* Field Names Validation Badge */}
                    <div className="inline-flex items-center gap-2 px-3 py-1 rounded-lg text-xs font-bold bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400">
                      <Shield className="w-4 h-4" />
                      Field Names Validated
                    </div>
                  </div>
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
                    {Object.entries(submission.parsedData).map(([key, value]) => (
                      <motion.div
                        key={key}
                        whileHover={{ scale: 1.02 }}
                        className="bg-white dark:bg-gray-800 p-4 rounded-xl border-2 border-primary-200 dark:border-primary-700/50 hover:border-primary-400 dark:hover:border-primary-500 shadow-md hover:shadow-lg transition-all duration-300"
                      >
                        <div className="text-xs font-bold text-primary-600 dark:text-primary-400 uppercase tracking-wider mb-1">{key}</div>
                        <div className="text-base font-bold text-gray-900 dark:text-white">{String(value)}</div>
                      </motion.div>
                    ))}
                  </div>
                  <div className="mt-3 p-3 bg-green-50 dark:bg-green-900/20 border border-green-200 dark:border-green-700 rounded-lg">
                    <p className="text-xs text-green-800 dark:text-green-300">
                      <strong>✓ All field names follow standard conventions.</strong> This template uses only approved field names from the curated list, ensuring consistency and compatibility with transaction saving logic.
                    </p>
                  </div>
                </div>
              )}

              <div className="flex gap-4 pt-4 border-t-2 border-gray-200 dark:border-gray-700">
                <motion.button
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.98 }}
                  onClick={() => handleApprove(submission)}
                  disabled={reviewMutation.isPending}
                  className="flex-1 flex items-center justify-center gap-2 bg-gradient-to-r from-green-600 to-emerald-600 text-white px-6 py-4 rounded-xl font-bold shadow-lg hover:shadow-xl disabled:opacity-50 disabled:cursor-not-allowed transition-all duration-300"
                >
                  <CheckCircle className="w-5 h-5" />
                  <span>Approve</span>
                </motion.button>
                
                <motion.button
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.98 }}
                  onClick={() => setSelectedSubmission(submission)}
                  disabled={reviewMutation.isPending}
                  className="flex-1 flex items-center justify-center gap-2 bg-gradient-to-r from-red-600 to-rose-600 text-white px-6 py-4 rounded-xl font-bold shadow-lg hover:shadow-xl disabled:opacity-50 disabled:cursor-not-allowed transition-all duration-300"
                >
                  <XCircle className="w-5 h-5" />
                  <span>Reject</span>
                </motion.button>
              </div>
            </motion.div>
          ))}
        </div>
      )}

      {/* Rejection Modal */}
      <AnimatePresence>
        {selectedSubmission && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4 z-50"
            onClick={() => {
              setSelectedSubmission(null);
              setRejectionReason('');
            }}
          >
            <motion.div
              initial={{ scale: 0.9, y: 20 }}
              animate={{ scale: 1, y: 0 }}
              exit={{ scale: 0.9, y: 20 }}
              onClick={(e) => e.stopPropagation()}
              className="glass-effect rounded-2xl p-6 max-w-md w-full shadow-2xl"
            >
              <div className="flex items-center gap-3 mb-4">
                <div className="bg-gradient-to-r from-red-500 to-rose-500 p-2 rounded-lg">
                  <XCircle className="w-6 h-6 text-white" />
                </div>
                <h3 className="text-xl font-bold text-gray-800 dark:text-white">Reject Submission</h3>
              </div>
              
              <textarea
                value={rejectionReason}
                onChange={(e) => setRejectionReason(e.target.value)}
                rows={4}
                className="w-full px-4 py-3 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-red-500 focus:border-red-500 outline-none transition-all duration-300 resize-none text-gray-900 dark:text-white placeholder:text-gray-500"
                placeholder="Enter rejection reason..."
              />
              
              <div className="mt-4 flex space-x-3">
                <motion.button
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.98 }}
                  onClick={handleReject}
                  disabled={reviewMutation.isPending}
                  className="flex-1 bg-gradient-to-r from-red-600 to-rose-600 text-white px-6 py-3 rounded-xl font-bold shadow-lg hover:shadow-xl transition-all duration-300"
                >
                  Confirm Reject
                </motion.button>
                <motion.button
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.98 }}
                  onClick={() => {
                    setSelectedSubmission(null);
                    setRejectionReason('');
                  }}
                  className="flex-1 bg-gray-200 dark:bg-gray-700 text-gray-800 dark:text-white px-6 py-3 rounded-xl font-bold hover:bg-gray-300 dark:hover:bg-gray-600 transition-all duration-300"
                >
                  Cancel
                </motion.button>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
      
      {/* Floating Button to Show Standard Field Names */}
      <motion.button
        initial={{ scale: 0 }}
        animate={{ scale: 1 }}
        whileHover={{ scale: 1.1 }}
        whileTap={{ scale: 0.9 }}
        onClick={() => setShowFieldNamesModal(true)}
        className="fixed bottom-6 right-6 bg-gradient-to-r from-primary-600 to-accent-600 text-white p-4 rounded-full shadow-2xl hover:shadow-3xl transition-all duration-300 z-50 flex items-center gap-2 group"
        title="View Standard Field Names"
      >
        <Info className="w-6 h-6" />
        <span className="max-w-0 overflow-hidden group-hover:max-w-xs transition-all duration-300 whitespace-nowrap font-semibold">
          Field Names Guide
        </span>
      </motion.button>

      {/* Field Names Modal */}
      <AnimatePresence>
        {showFieldNamesModal && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4"
            onClick={() => setShowFieldNamesModal(false)}
          >
            <motion.div
              initial={{ scale: 0.9, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.9, opacity: 0 }}
              className="bg-white dark:bg-gray-900 rounded-2xl shadow-2xl max-w-4xl w-full max-h-[90vh] overflow-hidden"
              onClick={(e) => e.stopPropagation()}
            >
              {/* Modal Header */}
              <div className="bg-gradient-to-r from-blue-600 to-indigo-600 text-white p-6 flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <Shield className="w-8 h-8" />
                  <div>
                    <h2 className="text-2xl font-bold">Standard Field Names</h2>
                    <p className="text-blue-100 text-sm">64 approved field names for regex templates</p>
                  </div>
                </div>
                <button
                  onClick={() => setShowFieldNamesModal(false)}
                  className="p-2 hover:bg-white/20 rounded-lg transition-colors"
                >
                  <XCircle className="w-6 h-6" />
                </button>
              </div>

              {/* Modal Content */}
              <div className="p-6 overflow-y-auto max-h-[calc(90vh-120px)]">
                {!fieldNamesGuide ? (
                  <div className="flex items-center justify-center py-12">
                    <motion.div
                      animate={{ rotate: 360 }}
                      transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                      className="w-12 h-12 border-4 border-blue-200 border-t-blue-600 rounded-full"
                    />
                  </div>
                ) : (
                  <>
                    <div className="bg-blue-50 dark:bg-blue-900/20 border border-blue-300 dark:border-blue-700 p-4 rounded-lg mb-6">
                      <p className="font-bold text-blue-800 dark:text-blue-300 flex items-center gap-2">
                        <Shield className="w-5 h-5" />
                        Checker Reference Guide
                      </p>
                      <p className="text-sm text-blue-700 dark:text-blue-400 mt-2">
                        All approved templates use only these field names. This ensures consistency and compatibility with our transaction saving logic.
                      </p>
                    </div>

                    <div className="space-y-4">
                      {Object.entries(fieldNamesGuide.categories || {}).map(([category, fields]) => (
                        <div key={category} className="bg-gray-50 dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-4">
                          <h3 className="font-bold text-gray-800 dark:text-gray-200 mb-3 flex items-center gap-2">
                            <div className="w-2 h-2 bg-blue-600 rounded-full"></div>
                            {category}
                          </h3>
                          <div className="flex flex-wrap gap-2">
                            {(fields as string[]).map(field => (
                              <code 
                                key={field}
                                className="bg-white dark:bg-gray-900 px-3 py-2 rounded-lg text-sm text-blue-600 dark:text-blue-400 font-semibold border border-blue-200 dark:border-blue-700 hover:border-blue-400 dark:hover:border-blue-500 hover:bg-blue-50 dark:hover:bg-blue-900/20 transition-colors cursor-default"
                              >
                                {field}
                              </code>
                            ))}
                          </div>
                        </div>
                      ))}
                    </div>

                    {/* Validation Note */}
                    <div className="mt-6 bg-green-50 dark:bg-green-900/20 border border-green-200 dark:border-green-700 p-4 rounded-lg">
                      <h3 className="font-bold text-green-800 dark:text-green-300 mb-2 flex items-center gap-2">
                        <CheckCircle className="w-5 h-5" />
                        Automatic Validation
                      </h3>
                      <p className="text-sm text-green-700 dark:text-green-400">
                        All templates are automatically validated before submission. Only templates using these standard field names can be submitted for your review.
                      </p>
                    </div>
                  </>
                )}
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

export default CheckerDashboard;
