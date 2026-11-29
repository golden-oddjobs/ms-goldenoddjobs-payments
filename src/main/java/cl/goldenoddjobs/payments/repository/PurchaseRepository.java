package cl.goldenoddjobs.payments.repository;

import cl.goldenoddjobs.payments.model.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

    List<Purchase> findByRequesterSubOrderByPaidAtDesc(String requesterSub);

    boolean existsByRequestId(Long requestId);
}
