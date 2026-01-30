package com.financemanager.repository;

import com.financemanager.entity.RegexRequest;
import com.financemanager.entity.RegexRequestStatus;
import com.financemanager.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for managing regex template creation requests.
 */
@Repository
public interface RegexRequestRepository extends JpaRepository<RegexRequest, Long> {
    
    List<RegexRequest> findByRequestedByOrderByRequestedAtDesc(User user);
    
    List<RegexRequest> findByStatusOrderByRequestedAtDesc(RegexRequestStatus status);

    List<RegexRequest> findBySenderAddressAndStatus(String senderAddress, RegexRequestStatus status);
    
    List<RegexRequest> findAllByOrderByRequestedAtDesc();
}
