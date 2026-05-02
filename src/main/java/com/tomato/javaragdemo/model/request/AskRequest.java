package com.tomato.javaragdemo.model.request;

import jakarta.validation.constraints.NotBlank;
/**
 * 问答接口的入参
 */
public class AskRequest {

    /*
    用户的问题不能为空

    @NotBlank
    这是参数校验注解,表示字符串不能为null,不能是空串,不能全为空格
     */

    @NotBlank(message = "消息不能为空!")
    private String question;

    public String getQuestion(){
        return question;
    }

    public void setQuestion(){
        this.question = question;
    }

}
