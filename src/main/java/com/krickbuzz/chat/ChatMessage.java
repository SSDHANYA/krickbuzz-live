package com.krickbuzz.chat;

import jakarta.persistence.*;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String type = "chat";   // lets the page tell chat from balls
    public String name;
    @Column(length = 200)
    public String text;
}