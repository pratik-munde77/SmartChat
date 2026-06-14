package com.smartchat.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    @Query("""
            SELECT c FROM Conversation c
            JOIN ConversationParticipant cp ON cp.conversation = c
            WHERE cp.id.userId = :userId
            ORDER BY c.updatedAt DESC
            """)
    List<Conversation> findAllByUserId(@Param("userId") UUID userId);
}
