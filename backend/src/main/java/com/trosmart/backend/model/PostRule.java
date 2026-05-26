package com.trosmart.backend.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "post_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rule_id")
    private Long ruleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @Column(name = "rule_text", nullable = false, length = 500)
    private String ruleText;

    @Column(name = "sort_order")
    private Integer sortOrder;
}