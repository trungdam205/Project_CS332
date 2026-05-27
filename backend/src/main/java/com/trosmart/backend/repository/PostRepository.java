package com.trosmart.backend.repository;

import com.trosmart.backend.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Stub repository — BE3 sẽ bổ sung các query cần thiết.
 * ChatService cần findById nên khai báo tối thiểu ở đây.
 */
public interface PostRepository extends JpaRepository<Post, Long> {
}
