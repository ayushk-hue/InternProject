import api from './api';
import { Transaction, FinancialSummary, PageResponse } from '../types';

/**
 * Transaction service for financial data and analytics.
 */

export const transactionService = {
  /**
   * Get user's transactions with filters.
   */
  getTransactions: async (params?: {
    dateFrom?: string;
    dateTo?: string;
    category?: string;
    transactionType?: string;
    page?: number;
    size?: number;
  }): Promise<PageResponse<Transaction>> => {
    const response = await api.get<PageResponse<Transaction>>('/transactions/my-transactions', {
      params,
    });
    return response.data;
  },

  /**
   * Get financial summary.
   */
  getSummary: async (): Promise<FinancialSummary> => {
    const response = await api.get<FinancialSummary>('/transactions/summary');
    return response.data;
  },

  /**
   * Get categories with counts.
   */
  getCategories: async (): Promise<Record<string, number>> => {
    const response = await api.get<Record<string, number>>('/transactions/categories');
    return response.data;
  },
};
