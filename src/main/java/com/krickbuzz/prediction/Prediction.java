package com.krickbuzz.prediction;

import jakarta.persistence.*;

@Entity
@Table(name = "predictions")
public class Prediction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long userId;
    public String userName;
    public int cycle;
    public int innings;
    public int overNo;
    public String bucket;
    public Integer points;
}