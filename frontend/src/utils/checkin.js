function isDone(value) {
  return Number(value) === 1;
}

function abnormalReason(checkin = {}) {
  return checkin.abnormalReason || '当前学生仍处于异常状态，请先修复材料问题';
}

function buildAction(completed, reason) {
  return {
    enabled: !completed && !reason,
    reason: completed ? '' : (reason || ''),
  };
}

export function getCheckinActionState(checkin = {}) {
  const abnormal = isDone(checkin.abnormalFlag);
  const abnormalMessage = abnormal ? abnormalReason(checkin) : '';
  const paymentSubmitted = isDone(checkin.paymentSubmitted);

  return {
    confirmPay: buildAction(
      isDone(checkin.paid),
      abnormal
        ? abnormalMessage
        : !paymentSubmitted
          ? '学生尚未提交缴费凭证'
          : !checkin.paymentProofFileId
            ? '学生尚未上传缴费凭证'
            : !isDone(checkin.infoCompleted)
              ? '需先完成信息填报'
              : !isDone(checkin.materialCompleted)
                ? '必交材料尚未真实完成'
                : ''
    ),
    confirmRegister: buildAction(
      isDone(checkin.registered),
      abnormal
        ? abnormalMessage
        : !isDone(checkin.paid)
          ? '需先完成缴费确认'
          : !isDone(checkin.materialCompleted)
            ? '必交材料尚未真实完成'
            : ''
    ),
    finalCheckin: buildAction(
      isDone(checkin.finalChecked),
      abnormal
        ? abnormalMessage
        : !isDone(checkin.infoCompleted)
          ? '需先完成信息填报'
          : !isDone(checkin.materialCompleted)
            ? '必交材料尚未真实完成'
            : !isDone(checkin.paid)
              ? '需先完成缴费确认'
              : !isDone(checkin.registered)
                ? '需先完成注册确认'
                : !isDone(checkin.itemsIssued)
                  ? '需先完成事项发放'
                  : ''
    ),
  };
}

export function getIssueActionState(checkin = {}, issueRow = {}) {
  if (issueRow.issueStatus !== 'PENDING') {
    return { enabled: false, reason: '' };
  }
  const actions = getCheckinActionState(checkin);
  const baseReason =
    isDone(checkin.abnormalFlag)
      ? abnormalReason(checkin)
      : !isDone(checkin.registered)
        ? '需先完成注册确认'
        : !isDone(checkin.materialCompleted)
          ? '必交材料尚未真实完成'
          : '';
  if (!baseReason && actions.finalCheckin.reason === '需先完成事项发放') {
    return { enabled: true, reason: '' };
  }
  return { enabled: !baseReason, reason: baseReason };
}
