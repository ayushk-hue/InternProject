import api from './api';
import { Submission, ReviewRequest } from '../types';

/**
 * Checker service for approval queue and review operations.
 */

export const checkerService = {
  /**
   * Get pending approval queue.
   */
  getPendingQueue: async (): Promise<Submission[]> => {
    const response = await api.get<Submission[]>('/checker/pending-queue');
    return response.data;
  },

  /**
   * Review submission (approve or reject).
   */
  reviewSubmission: async (id: number, data: ReviewRequest): Promise<Submission> => {
    const response = await api.post<Submission>(`/checker/review-submission/${id}`, data);
    return response.data;
  },

  /**
   * Get review history.
   */
  getReviewHistory: async (): Promise<Submission[]> => {
    const response = await api.get<Submission[]>('/checker/review-history');
    return response.data;
  },
};
