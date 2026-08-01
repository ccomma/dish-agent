package com.example.dish.control.graph.model;
import java.io.Serializable;
public record GraphWriteResult(boolean success,String status,String message,long version) implements Serializable { }
