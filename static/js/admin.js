/**
 * NeoPay 后台通用 JS
 */

// 页面加载完成后执行
$(document).ready(function() {
    // 自动关闭警告框
    setTimeout(function() {
        $('.alert').alert('close');
    }, 3000);
    
    // 确认删除对话框
    $('.btn-danger').click(function(e) {
        if (!confirm('确定要执行此删除操作吗？此操作不可撤销！')) {
            e.preventDefault();
            return false;
        }
    });
    
    // 表单提交前验证
    $('form').submit(function() {
        var requiredFields = $(this).find('[required]');
        var isValid = true;
        
        requiredFields.each(function() {
            if ($(this).val() === '') {
                $(this).addClass('is-invalid');
                isValid = false;
            } else {
                $(this).removeClass('is-invalid');
            }
        });
        
        return isValid;
    });
    
    // 移除无效样式
    $('input, select, textarea').on('input change', function() {
        if ($(this).val()!== '') {
            $(this).removeClass('is-invalid');
        }
    });
});
