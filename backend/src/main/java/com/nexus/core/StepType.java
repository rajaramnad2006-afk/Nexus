package com.nexus.core;

/** The ONLY operations a workflow may contain. AI output outside this list is rejected. */
public enum StepType { RECEIVE_INPUT, CLASSIFY, SENTIMENT_ANALYSIS, CONDITION_CHECK, SAVE_DATABASE, SEND_NOTIFICATION }
