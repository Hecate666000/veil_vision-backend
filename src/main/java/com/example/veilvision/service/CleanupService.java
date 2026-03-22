package com.example.veilvision.service;

import com.example.veilvision.model.entity.User;
import com.example.veilvision.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CleanupService {
    private static final Logger logger = LoggerFactory.getLogger(CleanupService.class);

    @Value("${app.verification.timeout.minutes:6}")
    private int timeoutMinutes;

    @Value("${app.verification.timeout.seconds:30}")
    private int timeoutSeconds;

    private final UserRepository userRepository;

    public CleanupService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void cleanupUnverifiedUsers() {
        logger.debug("Starting cleanup of unverified users (timeout: {}m {}s)", timeoutMinutes, timeoutSeconds);

        LocalDateTime cutoffTime = LocalDateTime.now()
                .minusMinutes(timeoutMinutes)
                .minusSeconds(timeoutSeconds);

        List<User> unverifiedUsers = userRepository.findUnverifiedUsersOlderThan(cutoffTime);

        if (!unverifiedUsers.isEmpty()) {
            logger.info("Found {} unverified users to delete (older than {})",
                    unverifiedUsers.size(), cutoffTime);

            for (User user : unverifiedUsers) {
                logger.info("Deleting unverified user - ID: {}, Username: {}, Email: {}, Created: {}",
                        user.getUserId(), user.getUserName(), user.getEmail(), user.getCreatedAt());
                userRepository.delete(user);
            }

            logger.info("Successfully deleted {} unverified users", unverifiedUsers.size());
        } else {
            logger.debug("No unverified users found for deletion");
        }
    }

    public boolean shouldDeleteUser(User user) {
        if (user.getVerifyMail()) {
            return false;
        }

        LocalDateTime cutoffTime = LocalDateTime.now()
                .minusMinutes(timeoutMinutes)
                .minusSeconds(timeoutSeconds);

        return user.getCreatedAt().isBefore(cutoffTime);
    }
}