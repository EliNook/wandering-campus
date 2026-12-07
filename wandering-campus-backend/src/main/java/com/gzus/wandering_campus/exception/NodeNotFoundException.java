package com.gzus.wandering_campus.exception;

/** 请求的剧情节点不存在。 */
public class NodeNotFoundException extends RuntimeException {

    public NodeNotFoundException() {
        super("剧情节点不存在");
    }
}
