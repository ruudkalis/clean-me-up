package com.effcode.clean.me.rest.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EmailRequest {

  /**
   * Max length set in adherence with RFC 5322: Internet Message Format
   * </p>
   * @see <a href="https://www.rfc-editor.org/info/rfc5322/#section-2.1.1">RFC 5322 section 2.1.1</a>
   */
  public static final int MAX_SUBJECT_LENGTH = 998;
  public static final int MAX_CONTENT_LENGTH = 65_000;

  @NotBlank
  @Email
  private String adr;

  @NotBlank
  @Size(max = MAX_SUBJECT_LENGTH)
  private String subject;

  @NotBlank
  @Size(max = MAX_CONTENT_LENGTH)
  private String content;

  public EmailRequest() {
  }

  public EmailRequest(String adr, String subject, String content) {
    this.adr = adr;
    this.subject = subject;
    this.content = content;
  }

  public String getAdr() {
    return adr;
  }

  public void setAdr(String adr) {
    this.adr = adr;
  }

  public String getSubject() {
    return subject;
  }

  public void setSubject(String subject) {
    this.subject = subject;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }
}
