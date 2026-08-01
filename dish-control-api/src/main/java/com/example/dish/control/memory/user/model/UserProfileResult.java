package com.example.dish.control.memory.user.model;

import java.io.Serializable;

public record UserProfileResult(boolean success, String status, String message,
                                UserProfile profile) implements Serializable { }
