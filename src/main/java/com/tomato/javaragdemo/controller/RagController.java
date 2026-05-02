package com.tomato.javaragdemo.controller;

import com.tomato.javaragdemo.model.request.AskRequest;
import com.tomato.javaragdemo.model.response.AskResponse;
import com.tomato.javaragdemo.service.RagService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @RestController
 *   表示这是一个 REST 风格控制器
 *   返回值默认会被转成 JSON
 *
 * @RequestMapping("/rag")
 *   表示当前控制器下所有接口都以 /rag 开头
 */

@RestController
@RequestMapping("/rag")
public class RagController {
    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    /**
     * @PostMapping("/ask")
     *   表示这是一个 POST 接口，路径是 /rag/ask
     *
     * @RequestBody
     *   表示把请求体里的 JSON 自动转成 AskRequest 对象
     *
     * @Valid
     *   表示开启参数校验，会配合 AskRequest 里的 @NotBlank 使用
     */
    @PostMapping("/ask")
    public AskResponse ask(@Valid @RequestBody AskRequest request){
        return ragService.ask(request.getQuestion());
    }

}
