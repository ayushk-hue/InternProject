import api from './api';
import type {
  ParseSMSRequest,
  ParsedSMSResponse,
  BulkParseSMSRequest,
  BulkParseSMSResponse,
  RegexRequest,
  Transaction,
  FinancialSummary,
  TransactionStats,
  PageResponse,
} from '../types';

/**
 * User Service - API client for USER role operations.
 * 
 * WHY: Centralized API calls make it easy to:
 * 1. Update endpoints in one place
 * 2. Add error handling consistently
 * 3. Mock for testing
 * 4. Type-check request/response data
 * 
 * All methods return promises that resolve to typed response data.
 */
export const userService = {
  /**
   * Parse a single SMS message and create transaction if successful.
   * 
   * WHY: Unlike maker parsing, this automatically creates transactions
   * without requiring checker approval - better UX for personal finance.
   */
  parseSMS: async (request: ParseSMSRequest): Promise<ParsedSMSResponse> => {
    const response = await api.post('/user/parse', request);
    return response.data;
  },

  /**
   * Parse multiple SMS messages in bulk format.
   * 
   * WHY: Bulk parsing saves time when processing multiple SMS messages
   * (e.g., monthly bank statements). Format: "SMS_TEXT | SENDER" per line.
   */
  parseBulkSMS: async (request: BulkParseSMSRequest): Promise<BulkParseSMSResponse> => {
    const response = await api.post('/user/parse/bulk', request);
    return response.data;
  },

  /**
   * Request a new regex template from makers.
   * 
   * WHY: When users encounter SMS from unknown senders, they can request
   * makers to create templates. This creates a feedback loop for template coverage.
   */
  requestRegexTemplate: async (request: RegexRequest): Promise<{ message: string }> => {
    const response = await api.post('/user/request-regex', request);
    return response.data;
  },

  /**
   * Get user's own regex template requests.
   */
  getMyRegexRequests: async (): Promise<RegexRequest[]> => {
    const response = await api.get('/user/my-regex-requests');
    return response.data;
  },

  /**
   * Get user's transactions with pagination and filters.
   * 
   * WHY: Pagination prevents loading all transactions at once (performance).
   * Filters allow users to find specific transactions quickly (e.g., all debits).
   */
  getUserTransactions: async (
    page: number = 0,
    size: number = 20,
    type?: string,
    category?: string
  ): Promise<PageResponse<Transaction>> => {
    const params: any = { page, size };
    if (type) params.type = type;
    if (category) params.category = category;

    const response = await api.get('/user/transactions', { params });
    return response.data;
  },

  /**
   * Get financial summary for the user.
   */
  getUserSummary: async (): Promise<FinancialSummary> => {
    const response = await api.get('/user/summary');
    return response.data;
  },

  /**
   * Get transaction statistics.
   */
  getUserStats: async (): Promise<TransactionStats> => {
    const response = await api.get('/user/stats');
    return response.data;
  },
};
