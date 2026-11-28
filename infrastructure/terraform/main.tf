# Reference AWS infrastructure (template - review and adapt before applying).
terraform {
  required_version = ">= 1.6"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 5.0" }
  }
}

variable "region" {
  type    = string
  default = "ap-south-1"
}

variable "project" {
  type    = string
  default = "realtime-analytics"
}

provider "aws" {
  region = var.region
}

# Container registries for the service images
resource "aws_ecr_repository" "service" {
  for_each             = toset(["analytics-backend", "analytics-frontend", "ml-service", "data-pipeline", "alerting-service"])
  name                 = "${var.project}/${each.key}"
  image_tag_mutability = "IMMUTABLE"
  image_scanning_configuration { scan_on_push = true }
}

# Bucket used by the serverless daily report
resource "aws_s3_bucket" "reports" {
  bucket = "${var.project}-reports-${data.aws_caller_identity.me.account_id}"
}

resource "aws_s3_bucket_public_access_block" "reports" {
  bucket                  = aws_s3_bucket.reports.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "reports" {
  bucket = aws_s3_bucket.reports.id
  rule {
    apply_server_side_encryption_by_default { sse_algorithm = "AES256" }
  }
}

data "aws_caller_identity" "me" {}

resource "aws_cloudwatch_log_group" "platform" {
  name              = "/${var.project}/platform"
  retention_in_days = 14
}

output "ecr_repositories" {
  value = { for k, v in aws_ecr_repository.service : k => v.repository_url }
}

output "reports_bucket" {
  value = aws_s3_bucket.reports.bucket
}
