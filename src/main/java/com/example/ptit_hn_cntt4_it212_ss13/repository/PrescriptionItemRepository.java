package com.example.ptit_hn_cntt4_it212_ss13.repository;

import com.example.ptit_hn_cntt4_it212_ss13.model.PrescriptionItem;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrescriptionItemRepository extends ListCrudRepository<PrescriptionItem, Long> {
    List<PrescriptionItem> findByPrescriptionId(Long prescriptionId);
}
