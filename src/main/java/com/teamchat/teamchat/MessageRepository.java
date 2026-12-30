package com.teamchat.teamchat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findTop50ByRoomOrderByIdDesc(String room);

    @Query("select m.room, count(m) from Message m group by m.room")
    List<Object[]> countByRoom();

    @Transactional
    void deleteByRoom(String room);
}