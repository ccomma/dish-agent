package com.example.dish.control.platform.model; import java.io.Serializable;
public record ReleaseResolveResult(boolean success,String status,String selectedVersion,int bucket) implements Serializable { }
