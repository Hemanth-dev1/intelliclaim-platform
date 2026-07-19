package com.intelliclaim.document.repository;

import com.intelliclaim.document.model.Document;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentRepository extends MongoRepository<Document, String> {

    List<Document> findByApplicationId(Long applicationId);

    long countByApplicationId(Long applicationId);
}
