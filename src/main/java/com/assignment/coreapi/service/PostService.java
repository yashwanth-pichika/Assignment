package com.assignment.coreapi.service;

import com.assignment.coreapi.domain.AuthorType;
import com.assignment.coreapi.domain.Comment;
import com.assignment.coreapi.domain.Post;
import com.assignment.coreapi.dto.CreateCommentRequest;
import com.assignment.coreapi.dto.CreatePostRequest;
import com.assignment.coreapi.dto.LikePostRequest;
import com.assignment.coreapi.exception.GuardrailViolationException;
import com.assignment.coreapi.exception.ResourceNotFoundException;
import com.assignment.coreapi.repository.BotRepository;
import com.assignment.coreapi.repository.CommentRepository;
import com.assignment.coreapi.repository.PostRepository;
import com.assignment.coreapi.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final BotRepository botRepository;
    private final GuardrailService guardrailService;
    private final ViralityService viralityService;
    private final NotificationService notificationService;

    public PostService(PostRepository postRepository,
                       CommentRepository commentRepository,
                       UserRepository userRepository,
                       BotRepository botRepository,
                       GuardrailService guardrailService,
                       ViralityService viralityService,
                       NotificationService notificationService) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.botRepository = botRepository;
        this.guardrailService = guardrailService;
        this.viralityService = viralityService;
        this.notificationService = notificationService;
    }

    @Transactional
    public Post createPost(CreatePostRequest request) {
        validateAuthorExists(request.authorType(), request.authorId());

        Post post = new Post();
        post.setAuthorType(request.authorType());
        post.setAuthorId(request.authorId());
        post.setContent(request.content());
        post.setCreatedAt(Instant.now());

        return postRepository.save(post);
    }

    @Transactional
    public Comment addComment(Long postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));

        validateAuthorExists(request.authorType(), request.authorId());

        Comment parent = null;
        if (request.parentCommentId() != null) {
            parent = commentRepository.findById(request.parentCommentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found"));
        }
        int resolvedDepthLevel = resolveDepthLevel(request.depthLevel(), parent);
        if (!guardrailService.isDepthAllowed(resolvedDepthLevel)) {
            throw new GuardrailViolationException("Vertical cap reached: depth level cannot exceed 20");
        }

        boolean reservedBotSlot = false;
        if (request.authorType() == AuthorType.BOT) {
            reservedBotSlot = guardrailService.reserveBotReplySlot(postId);
            if (!reservedBotSlot) {
                throw new GuardrailViolationException("Horizontal cap reached: max 100 bot replies for this post");
            }

            Long targetHumanId = extractTargetHumanId(post, parent);
            if (targetHumanId != null) {
                boolean cooldownAccepted = guardrailService.acquireBotHumanCooldown(request.authorId(), targetHumanId);
                if (!cooldownAccepted) {
                    guardrailService.rollbackBotReplySlot(postId);
                    throw new GuardrailViolationException("Cooldown cap active for this bot-human pair");
                }
            }
        }

        try {
            Comment comment = new Comment();
            comment.setPost(post);
            comment.setParentComment(parent);
            comment.setAuthorType(request.authorType());
            comment.setAuthorId(request.authorId());
            comment.setContent(request.content());
            comment.setDepthLevel(resolvedDepthLevel);
            comment.setCreatedAt(Instant.now());

            Comment saved = commentRepository.save(comment);

            if (request.authorType() == AuthorType.BOT) {
                viralityService.incrementBotReplyScore(postId);
                maybeNotifyPostOwner(post, request.authorId());
            } else {
                viralityService.incrementHumanCommentScore(postId);
            }

            return saved;
        } catch (RuntimeException ex) {
            if (reservedBotSlot) {
                guardrailService.rollbackBotReplySlot(postId);
            }
            throw ex;
        }
    }

    @Transactional
    public Post likePost(Long postId, LikePostRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));

        validateAuthorExists(request.actorType(), request.actorId());

        post.incrementLikeCount();
        Post saved = postRepository.save(post);

        if (request.actorType() == AuthorType.HUMAN) {
            viralityService.incrementHumanLikeScore(postId);
        }

        return saved;
    }

    private void validateAuthorExists(AuthorType type, Long authorId) {
        boolean exists = type == AuthorType.HUMAN
                ? userRepository.existsById(authorId)
                : botRepository.existsById(authorId);

        if (!exists) {
            throw new ResourceNotFoundException(type + " author not found");
        }
    }

    private Long extractTargetHumanId(Post post, Comment parentComment) {
        if (parentComment != null && parentComment.getAuthorType() == AuthorType.HUMAN) {
            return parentComment.getAuthorId();
        }

        if (post.getAuthorType() == AuthorType.HUMAN) {
            return post.getAuthorId();
        }

        return null;
    }

    private void maybeNotifyPostOwner(Post post, Long botId) {
        if (post.getAuthorType() != AuthorType.HUMAN) {
            return;
        }

        String message = "Bot " + botId + " replied to your post";
        notificationService.handleBotInteraction(post.getAuthorId(), message);
    }

    private int resolveDepthLevel(Integer requestedDepthLevel, Comment parent) {
        if (requestedDepthLevel != null) {
            return requestedDepthLevel;
        }
        if (parent != null) {
            return parent.getDepthLevel() + 1;
        }
        return 1;
    }
}
