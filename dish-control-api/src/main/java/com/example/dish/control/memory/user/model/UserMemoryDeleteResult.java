package com.example.dish.control.memory.user.model;

import java.io.Serializable;

public record UserMemoryDeleteResult(boolean success, String status, String message) implements Serializable { }
