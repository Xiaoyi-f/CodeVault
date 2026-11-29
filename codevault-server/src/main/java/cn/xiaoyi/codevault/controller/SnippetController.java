package cn.xiaoyi.codevault.controller;

import cn.xiaoyi.codevault.common.BaseResponse;
import cn.xiaoyi.codevault.common.ResultUtils;
import cn.xiaoyi.codevault.model.dto.SnippetQueryDTO;
import cn.xiaoyi.codevault.model.dto.SnippetSaveDTO;
import cn.xiaoyi.codevault.model.vo.ImportResultVO;
import cn.xiaoyi.codevault.model.vo.NameValueVO;
import cn.xiaoyi.codevault.model.vo.SnippetDetailVO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import cn.xiaoyi.codevault.service.LineNoteService;
import cn.xiaoyi.codevault.service.SnippetService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 片段接口 只做参数接收与结果包装
@Validated
@RestController
@RequestMapping("/snippet")
@RequiredArgsConstructor
public class SnippetController {

    private final SnippetService snippetService;

    private final LineNoteService lineNoteService;

    // 分页查询片段
    @GetMapping("/page")
    public BaseResponse<IPage<SnippetVO>> page(@Validated SnippetQueryDTO queryDTO) {
        return ResultUtils.success(snippetService.pageSnippet(queryDTO));
    }

    // 片段详情 含完整代码与行注解
    @GetMapping("/{id}")
    public BaseResponse<SnippetDetailVO> getById(@PathVariable Long id) {
        return ResultUtils.success(snippetService.getDetail(id));
    }

    // 新增片段
    @PostMapping
    public BaseResponse<Long> save(@Valid @RequestBody SnippetSaveDTO saveDTO) {
        return ResultUtils.success(snippetService.saveSnippet(saveDTO));
    }

    // 修改片段
    @PutMapping
    public BaseResponse<Void> update(@Valid @RequestBody SnippetSaveDTO saveDTO) {
        snippetService.updateSnippet(saveDTO);
        return ResultUtils.success(null);
    }

    // 删除片段 逻辑删除
    @DeleteMapping("/{id}")
    public BaseResponse<Void> remove(@PathVariable Long id) {
        snippetService.removeSnippet(id);
        return ResultUtils.success(null);
    }

    // 批量导入 幂等
    @PostMapping("/import")
    public BaseResponse<ImportResultVO> importBatch(@Valid @RequestBody List<SnippetSaveDTO> list) {
        return ResultUtils.success(snippetService.importSnippets(list));
    }

    // 收藏切换 返回最新状态
    @PutMapping("/{id}/favorite")
    public BaseResponse<Integer> toggleFavorite(@PathVariable Long id) {
        return ResultUtils.success(snippetService.toggleFavorite(id));
    }

    // 单独保存某片段的行注解
    @PutMapping("/{id}/lines")
    public BaseResponse<Void> saveLines(@PathVariable Long id,
                                        @Valid @RequestBody List<SnippetSaveDTO.LineNoteItem> lines) {
        lineNoteService.replaceLines(id, lines);
        return ResultUtils.success(null);
    }

    // 设置掌握度 0 到 5
    @PutMapping("/{id}/mastery")
    public BaseResponse<Void> updateMastery(@PathVariable Long id,
                                            @RequestParam @Min(0) @Max(5) Integer mastery) {
        snippetService.updateMastery(id, mastery);
        return ResultUtils.success(null);
    }

    // 全部分类字典
    @GetMapping("/meta/categories")
    public BaseResponse<List<NameValueVO>> categories() {
        return ResultUtils.success(snippetService.listCategories());
    }

    // 标签云
    @GetMapping("/meta/tags")
    public BaseResponse<List<NameValueVO>> tags() {
        return ResultUtils.success(snippetService.listTagCloud());
    }
}
