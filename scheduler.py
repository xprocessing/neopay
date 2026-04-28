"""
定时任务核心模块
包含：日志自动清理任务
"""
import logging
from apscheduler.schedulers.background import BackgroundScheduler
from apscheduler.triggers.cron import CronTrigger

from config import SCHEDULER_HOUR, SCHEDULER_MINUTE

# 配置日志
logger = logging.getLogger(__name__)

# 定时任务调度器
scheduler = None

def start_scheduler():
    """
    启动定时任务调度器
    """
    global scheduler
    
    if scheduler is not None:
        return
    
    # 创建调度器
    scheduler = BackgroundScheduler()
    
    # 添加日志自动清理任务
    # 执行周期：每日凌晨 2 点
    scheduler.add_job(
        func=run_log_cleanup,
        trigger=CronTrigger(hour=SCHEDULER_HOUR, minute=SCHEDULER_MINUTE),
        id="log_cleanup_job",
        name="日志自动清理任务",
        replace_existing=True,
    )
    
    # 启动调度器
    scheduler.start()
    
    logger.info("定时任务调度器已启动")

def stop_scheduler():
    """
    停止定时任务调度器
    """
    global scheduler
    
    if scheduler is not None:
        scheduler.shutdown()
        scheduler = None
        
        logger.info("定时任务调度器已停止")

def run_log_cleanup():
    """
    执行日志清理任务
    """
    from app.models import SessionLocal
    from app.service.scheduler_service import run_daily_log_cleanup
    
    logger.info("开始执行日志清理任务")
    
    db = SessionLocal()
    try:
        # 执行日志清理
        success, result_msg = run_daily_log_cleanup(db)
        
        if success:
            logger.info(f"日志清理任务执行成功: {result_msg}")
        else:
            logger.error(f"日志清理任务执行失败: {result_msg}")
    except Exception as e:
        logger.error(f"日志清理任务执行异常: {str(e)}")
    finally:
        db.close()

if __name__ == "__main__":
    """
    测试定时任务
    """
    # 配置日志格式
    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s - %(name)s - %(levelname)s - %(message)s"
    )
    
    # 启动调度器
    start_scheduler()
    
    try:
        # 保持主线程运行
        import time
        while True:
            time.sleep(1)
    except (KeyboardInterrupt, SystemExit):
        # 停止调度器
        stop_scheduler()
