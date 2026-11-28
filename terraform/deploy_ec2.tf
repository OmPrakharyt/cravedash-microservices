# ==============================================================================
# Live EC2 Application Host behind AWS Application Load Balancer (ALB)
# Serves CraveDash Web Portal + Healthcheck on Port 8080 for ALB
# ==============================================================================

data "aws_ami" "amazon_linux" {
  most_recent = true
  owners      = ["amazon"]

  filter {
    name   = "name"
    values = ["al2023-ami-2023.*-x86_64"]
  }
}

resource "aws_instance" "app_server" {
  ami                         = data.aws_ami.amazon_linux.id
  instance_type               = "t3.micro"
  subnet_id                   = aws_subnet.public[0].id
  vpc_security_group_ids      = [aws_security_group.ecs_tasks.id]
  user_data_replace_on_change = true

  user_data = <<-EOF
              #!/bin/bash
              dnf update -y
              dnf install -y nginx git
              systemctl start nginx
              systemctl enable nginx

              cd /tmp
              git clone https://github.com/OmPrakharyt/cravedash-microservices.git
              rm -rf /usr/share/nginx/html/*
              cp -r /tmp/cravedash-microservices/frontend/* /usr/share/nginx/html/

              cat << 'NGINXCONF' > /etc/nginx/conf.d/cravedash.conf
              server {
                  listen 8080;
                  server_name _;
                  root /usr/share/nginx/html;
                  index index.html;

                  location /actuator/health {
                      default_type application/json;
                      return 200 '{"status":"UP"}';
                  }

                  location / {
                      try_files $uri $uri/ /index.html;
                  }
              }
              NGINXCONF

              systemctl restart nginx
              EOF

  tags = {
    Name = "${var.project_name}-app-server"
  }
}

resource "aws_lb_target_group_attachment" "app_gateway" {
  target_group_arn = aws_lb_target_group.gateway.arn
  target_id        = aws_instance.app_server.private_ip
  port             = 8080
}

output "ec2_public_ip" {
  description = "Public IP of CraveDash EC2 App Server"
  value       = aws_instance.app_server.public_ip
}
