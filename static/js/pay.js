/**
 * NeoPay 支付页面 JS
 * 处理支付逻辑、轮询、倒计时
 */

// 支付状态
var pay_in_progress = false;
var polling_interval = null;
var timer_interval = null;
var remaining_seconds = 1800; // 30分钟

/**
 * 开始支付
 */
function startPay() {
    if (pay_in_progress) {
        return; // 防止重复提交
    }
    
    var payType = $('#pay-type').val();
    var orderNo = $('#order-no').val();
    
    if (!payType ||!orderNo) {
        alert('支付参数错误');
        return;
    }
    
    // 防重复提交，按钮锁定3秒
    pay_in_progress = true;
    $('#pay-button').prop('disabled', true);
    setTimeout(function() {
        pay_in_progress = false;
        $('#pay-button').prop('disabled', false);
    }, 3000);
    
    // 调用后端接口获取支付链接
    $.ajax({
        url: '/api/pay/get-pay-url',
        type: 'POST',
        data: {
            order_no: orderNo,
            pay_type: payType
        },
        success: function(response) {
            if (response.code === 0) {
                // 显示二维码
                showQRCode(response.data.pay_url);
                
                // 开始倒计时
                startTimer();
                
                // 开始轮询订单状态
                startPolling(orderNo);
            } else {
                alert(response.msg);
                resetPayButton();
            }
        },
        error: function() {
            alert('获取支付链接失败');
            resetPayButton();
        }
    });
}

/**
 * 显示二维码
 */
function showQRCode(url) {
    $('#qrcode-container').show();
    $('#pay-type-text').text($('#pay-type').find('option:selected').text());
    
    // 生成二维码
    $('#qrcode').empty();
    new QRCode(document.getElementById('qrcode'), {
        text: url,
        width: 200,
        height: 200
    });
}

/**
 * 开始倒计时
 */
function startTimer() {
    $('#pay-timer').show();
    remaining_seconds = 1800;
    
    timer_interval = setInterval(function() {
        remaining_seconds--;
        $('#timer-count').text(remaining_seconds);
        
        if (remaining_seconds <= 0) {
            clearInterval(timer_interval);
            alert('支付超时，请重新下单');
            resetPayButton();
        }
    }, 1000);
}

/**
 * 开始轮询订单状态
 */
function startPolling(orderNo) {
    polling_interval = setInterval(function() {
        $.ajax({
            url: '/api/order/query',
            type: 'POST',
            data: {
                order_no: orderNo
            },
            success: function(response) {
                if (response.code === 0 && response.data.pay_status === 1) {
                    // 支付成功
                    clearInterval(polling_interval);
                    clearInterval(timer_interval);
                    
                    $('#pay-status').show();
                    $('#qrcode-container').hide();
                    $('#pay-timer').hide();
                    $('#pay-button').hide();
                    
                    // 跳转回 return_url
                    setTimeout(function() {
                        var returnUrl = $('#return-url').val();
                        if (returnUrl) {
                            window.location.href = returnUrl;
                        } else {
                            window.location.href = '/';
                        }
                    }, 2000);
                }
            }
        });
    }, 3000); // 每3秒轮询一次
}

/**
 * 重置支付按钮
 */
function resetPayButton() {
    pay_in_progress = false;
    $('#pay-button').prop('disabled', false);
    $('#pay-button').text('立即支付');
}
