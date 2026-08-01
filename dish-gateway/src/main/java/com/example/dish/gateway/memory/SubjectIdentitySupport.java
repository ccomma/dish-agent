package com.example.dish.gateway.memory;

import java.util.regex.Pattern;

/** 租户内 subject header 的统一格式约束。 */
public final class SubjectIdentitySupport {
    private static final Pattern SUBJECT = Pattern.compile("[A-Za-z0-9._:-]{1,128}");
    private SubjectIdentitySupport() { }
    public static boolean isValid(String subjectId) { return subjectId != null && SUBJECT.matcher(subjectId).matches(); }
}
