package com.trosmart.backend.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Stub entity — BE3 sẽ bổ sung đầy đủ fields.
 * Conversation cần FK tới Post nên khai báo tối thiểu ở đây.
 */
@Entity
@Table(name = "Post")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "post_id")
    private Long postId;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    // BE3 thêm các fields còn lại vào đây
}
