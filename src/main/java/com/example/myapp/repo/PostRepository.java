package com.example.myapp.repo;

import com.example.myapp.domain.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {
    Page<Post> findByTerbitTrueOrderByTarikhTerbitDescIdDesc(Pageable pageable);
    Optional<Post> findBySlugAndTerbitTrue(String slug);
    Optional<Post> findBySlug(String slug);
    Page<Post> findByTajukContainingIgnoreCaseOrPenulisContainingIgnoreCase(String a, String b, Pageable p);
}
