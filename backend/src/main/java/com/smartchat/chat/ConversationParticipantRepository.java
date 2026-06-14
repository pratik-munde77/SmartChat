package com.smartchat.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, ConversationParticipantId> {

    List<ConversationParticipant> findByConversationId(UUID conversationId);

    Optional<ConversationParticipant> findByConversationIdAndIdUserId(UUID conversationId, UUID userId);

    @Modifying
    @Query("""
            UPDATE ConversationParticipant cp
            SET cp.unreadCount = cp.unreadCount + 1
            WHERE cp.conversation.id = :conversationId AND cp.id.userId <> :senderId
            """)
    void incrementUnreadForOthers(@Param("conversationId") UUID conversationId, @Param("senderId") UUID senderId);

    @Modifying
    @Query("""
            UPDATE ConversationParticipant cp
            SET cp.unreadCount = 0
            WHERE cp.conversation.id = :conversationId AND cp.id.userId = :userId
            """)
    void clearUnread(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);
}
