package com.base.boot.controller;

import com.base.boot.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 免鉴权健康检查：启动后先访问它确认后端活着。 */
@RestController
@Tag(name = "健康检查")
public class HealthController {

    @GetMapping("/health")
    @Operation(summary = "健康检查，返回 ok")
    public Result<String> health() {
        return Result.ok("ok");
    }
}
