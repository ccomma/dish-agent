package com.example.dish.control.platform.model; import java.io.Serializable;
public record PlatformWriteResult(boolean success,String status,String message,long version) implements Serializable { }
