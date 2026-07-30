import { Modal, Form, Input, App } from 'antd'
import { useState } from 'react'
import { questionsApi } from '../api/client'

export function ReplyModal({ question, onClose, onReplied }) {
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const { message } = App.useApp()

  const handleOk = async () => {
    const values = await form.validateFields()
    setLoading(true)
    try {
      const updated = await questionsApi.reply(question.id, values.text)
      message.success('Reply sent — question marked as resolved')
      onReplied(updated)
      form.resetFields()
    } catch {
      message.error('Failed to send reply')
    } finally {
      setLoading(false)
    }
  }

  return (
    <Modal
      title={`Reply to ${question?.buyerName}`}
      open={!!question}
      onOk={handleOk}
      onCancel={onClose}
      okText="Send Reply"
      confirmLoading={loading}
      destroyOnClose
    >
      {question && (
        <>
          <p style={{ background: '#f5f5f5', padding: 12, borderRadius: 6, marginBottom: 16 }}>
            <strong>Question:</strong> {question.text}
          </p>
          <Form form={form} layout="vertical">
            <Form.Item
              name="text"
              label="Your reply"
              rules={[{ required: true, message: 'Reply cannot be empty' }]}
            >
              <Input.TextArea rows={4} placeholder="Type your reply here..." />
            </Form.Item>
          </Form>
        </>
      )}
    </Modal>
  )
}
