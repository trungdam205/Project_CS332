package com.trosmart.backend.service;

import com.trosmart.backend.entity.Post;
import com.trosmart.backend.entity.PostImage;
import com.trosmart.backend.repository.PostImageRepository;
import com.trosmart.backend.repository.PostRepository;
import com.trosmart.backend.util.FileStorageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PostImageService {

    private final PostImageRepository postImageRepository;
    private final PostRepository postRepository;
    private final FileStorageUtil fileStorageUtil;

    @Transactional
    public PostImage uploadImage(Long postId, MultipartFile file) throws IOException {
        // Validate post exists
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found with id: " + postId));

        // Upload file to Cloudinary under 'posts' subdirectory
        String url = fileStorageUtil.store(file, "posts");

        // Create PostImage record in DB with the Cloudinary URL
        PostImage postImage = PostImage.builder()
                .post(post)
                .postImageUrl(url)
                .sortOrder(0)
                .build();

        return postImageRepository.save(postImage);
    }

    public List<PostImage> getImagesByPostId(Long postId) {
        // Validate post exists
        if (!postRepository.existsById(postId)) {
            throw new RuntimeException("Post not found with id: " + postId);
        }
        return postImageRepository.findByPostPostId(postId);
    }

    @Transactional
    public void deleteImage(Long postId, Long imageId) {
        PostImage postImage = postImageRepository.findByImageIdAndPostPostId(imageId, postId)
                .orElseThrow(() -> new RuntimeException("Image not found for this post"));

        // Delete image from Cloudinary
        fileStorageUtil.delete(postImage.getPostImageUrl());

        // Delete from DB
        postImageRepository.delete(postImage);
    }
}

